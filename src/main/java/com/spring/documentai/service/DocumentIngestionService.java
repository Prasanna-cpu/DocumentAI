package com.spring.documentai.service;


import com.spring.documentai.entity.DocumentMetadata;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {Exception.class, RuntimeException.class})
@Slf4j
public class DocumentIngestionService {
    public Integer ingest(DocumentMetadata savedDocumentMetaData, List<Document> parsedDocs) {
        // TODO : implement ingest()
        return 0;
    }
}
