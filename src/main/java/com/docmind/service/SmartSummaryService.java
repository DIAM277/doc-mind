package com.docmind.service;

import com.docmind.entity.DocumentRecord;
import com.docmind.repository.DocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

@Service
@Slf4j
public class SmartSummaryService {

    private final DocumentRepository documentRepository;
    private final ChatModel localChatModel;
    private final ChatModel cloudChatModel;

    // 动态注入
    @Autowired
    public SmartSummaryService(
            DocumentRepository documentRepository,
            @Qualifier("ollamaChatModel") ChatModel localChatModel,
            @Qualifier("deepSeekChatModel") ChatModel cloudChatModel
    ) {
        this.documentRepository = documentRepository;
        this.localChatModel = localChatModel;
        this.cloudChatModel = cloudChatModel;
    }

    public String generateSummary(MultipartFile file, boolean useCloud, String style) throws IOException {

        // 1. 计算 MD5
        String md5 = DigestUtils.md5Hex(file.getInputStream());

        // 当前选用模型
        String currentModelName = useCloud ? "DeepSeek-V3" : "Local-Qwen";
        log.info("查询缓存 Key -> MD5: {}, 模型: {}, 风格: {}", md5, currentModelName, style);

        // 查询数据库是否有此前数据
        Optional<DocumentRecord> cache = documentRepository.findByMd5HashAndModelUsedAndStyle(md5, currentModelName, style);

        if (cache.isPresent()) {
            log.info("🔥 命中精确缓存！直接返回。");
            return cache.get().getSummary();
        }

        // --- 缓存未命中，开始 AI 处理 ---
        log.info("未命中缓存，开始调用 AI...");

        TikaDocumentReader reader = new TikaDocumentReader(new InputStreamResource(file.getInputStream()));
        String content = reader.get().get(0).getText();

        if (!useCloud && content.length() > 5000) {
            content = content.substring(0, 5000) + "...(截断)";
        }

        String promptText = String.format("""
                你是一个专业的文档分析助手。请阅读以下文档内容，并按照【%s】的风格，
                生成一份结构清晰的摘要。
                文档内容：
                %s
                """, style, content);

        String summary;
        if (useCloud) {
            summary = cloudChatModel.call(promptText);
        } else {
            summary = localChatModel.call(promptText);
        }

        // 数据存库
        DocumentRecord record = new DocumentRecord(
                file.getOriginalFilename(),
                md5,
                summary,
                currentModelName,
                style
        );
        documentRepository.save(record);
        log.info("✅ 结果已保存 (包含风格信息)");

        return summary;
    }
}