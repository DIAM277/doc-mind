package com.docmind.controller;

import com.docmind.entity.DocumentRecord;
import com.docmind.service.SmartSummaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/doc")
@CrossOrigin(origins = "*")
public class DocumentController {

    @Autowired
    private SmartSummaryService smartSummaryService;

    /**
     * 流式摘要接口
     * produces = MediaType.TEXT_EVENT_STREAM_VALUE (告诉浏览器这是流)
     */
    @PostMapping(value = "/summary/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> generateSummaryStream(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "useCloud", defaultValue = "false") boolean useCloud,
            @RequestParam(value = "style", defaultValue = "标准") String style
    ) throws IOException {

        // 直接返回 Service 层的 Flux
        return smartSummaryService.generateSummaryStream(file, useCloud, style);
    }

    /**
     * 获取历史记录
     * 参数: type (可选) -> "local" 或 "cloud"
     */
    @GetMapping("/history")
    public ResponseEntity<List<DocumentRecord>> getHistory(
            @RequestParam(value = "type", required = false) String type
    ) {
        return ResponseEntity.ok(smartSummaryService.getHistory(type));
    }
}