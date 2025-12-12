package com.docmind.repository;

import com.docmind.entity.DocumentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<DocumentRecord, Long> {
    
    // 核心查询方法：SELECT * FROM document_record WHERE md5_hash = ?
    Optional<DocumentRecord> findByMd5Hash(String md5Hash);

    // 查询优化
    Optional<DocumentRecord> findByMd5HashAndModelUsedAndStyle(String md5Hash, String modelUsed, String style);
}