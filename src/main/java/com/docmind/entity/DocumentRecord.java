package com.docmind.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "document_record")
@Data
@NoArgsConstructor
public class DocumentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 原始文件名
    private String fileName;

    // 文件MD5值
    @Column(length = 32, nullable = false)
    private String md5Hash;

    // AI生成的摘要内容
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String summary;

    // 记录是用哪个模型生成的 (Report: DeepSeek / Local: Qwen)
    private String modelUsed;

    // 生成风格
    private String style;

    // 创建时间
    private LocalDateTime createTime;

    // 构造函数方便创建对象
    public DocumentRecord(String fileName, String md5Hash, String summary, String modelUsed, String style) {
        this.fileName = fileName;
        this.md5Hash = md5Hash;
        this.summary = summary;
        this.modelUsed = modelUsed;
        this.style = style;
        this.createTime = LocalDateTime.now();
    }
}