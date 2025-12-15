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
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;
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

    public Flux<String> generateSummaryStream(MultipartFile file, boolean useCloud, String style) throws IOException {

        // 1. 计算 MD5
        String md5 = DigestUtils.md5Hex(file.getInputStream());

        // 当前选用模型
        String currentModelName = useCloud ? "DeepSeek-V3" : "Local-Qwen";
        log.info("查询缓存 Key -> MD5: {}, 模型: {}, 风格: {}", md5, currentModelName, style);

        // 查询数据库是否有此前数据
        Optional<DocumentRecord> cache = documentRepository.findByMd5HashAndModelUsedAndStyle(md5, currentModelName, style);

        if (cache.isPresent()) {
            log.info("🔥 命中精确缓存！直接返回。");
            return Flux.just(cache.get().getSummary());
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

        ChatModel targetModel = useCloud ? cloudChatModel : localChatModel;

        // 收集完整流内容存储到数据库
        StringBuilder fullContentBuilder = new StringBuilder();

        return targetModel.stream(promptText)
                .doOnNext(chunk -> {
                    // 每次收到一个片段(chunk)，就拼接到 StringBuilder 中
                    if (chunk != null) {
                        fullContentBuilder.append(chunk);
                    }
                })
                .doOnComplete(() -> {
                    // 流结束时，保存到数据库
                    String finalSummary = fullContentBuilder.toString();
                    if (!finalSummary.isBlank()) {
                        DocumentRecord record = new DocumentRecord(
                                file.getOriginalFilename(),
                                md5,
                                finalSummary,
                                currentModelName,
                                style
                        );
                        documentRepository.save(record);
                        log.info("✅ 流式生成结束，结果已保存到数据库");
                    }
                })
                .doOnError(e -> log.error("❌ 流式生成出错", e));
    }

    /**
     * 获取历史记录 (支持筛选)
     * @param filterType 筛选类型: "local", "cloud", 或 null/空 (表示全部)
     */
    public List<DocumentRecord> getHistory(String filterType) {
        // 默认按创建时间倒序
        Sort sort = Sort.by(Sort.Direction.DESC, "createTime");

        if ("local".equals(filterType)) {
            // 筛选本地模型 (关键词 Local)
            return documentRepository.findByModelUsedContaining("Local", sort);
        } else if ("cloud".equals(filterType)) {
            // 筛选云端模型 (关键词 DeepSeek)
            return documentRepository.findByModelUsedContaining("DeepSeek", sort);
        } else {
            // 查询全部
            return documentRepository.findAll(sort);
        }
    }

}