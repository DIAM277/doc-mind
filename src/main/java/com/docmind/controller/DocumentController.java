package com.docmind.controller;

import com.docmind.service.SmartSummaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/doc")
@CrossOrigin(origins = "*")
public class DocumentController {

    @Autowired
    private SmartSummaryService smartSummaryService;

    /**
     * 文档摘要接口
     * 请求方式: POST
     * 参数: file (文件), useCloud (是否用云端), style (风格)
     */
    @PostMapping("/summary")
    public ResponseEntity<String> generateSummary(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "useCloud", defaultValue = "false") boolean useCloud,
            @RequestParam(value = "style", defaultValue = "标准") String style
    ) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body("请先上传文件！");
            }

            // 调用核心业务逻辑
            String summary = smartSummaryService.generateSummary(file, useCloud, style);
            
            // 返回成功结果 (200 OK)
            return ResponseEntity.ok(summary);

        } catch (Exception e) {
            e.printStackTrace();
            // 返回错误信息 (500 Error)
            return ResponseEntity.internalServerError().body("生成失败: " + e.getMessage());
        }
    }
}