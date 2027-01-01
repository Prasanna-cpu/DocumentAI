package com.spring.documentai.service;


import com.spring.documentai.dto.DocumentMetadataDTO;
import com.spring.documentai.dto.DocumentResponseDTO;
import com.spring.documentai.entity.DocumentMetadata;
import com.spring.documentai.entity.User;
import com.spring.documentai.enums.DocumentStatus;
import com.spring.documentai.exception.DocumentProcessingException;
import com.spring.documentai.exception.ResourceNotFoundException;
import com.spring.documentai.repository.DocumentMetadataRepository;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.modelmapper.ModelMapper;
import org.springframework.ai.document.Document;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {Exception.class, RuntimeException.class, DocumentProcessingException.class})
@Slf4j
public class DocumentMetadataService {

    private final DocumentMetadataRepository documentMetadataRepository;
    private final DocumentParserService parserService;
    private final DocumentIngestionService ingestionService;
    private final ModelMapper modelMapper;
    private final JdbcTemplate jdbcTemplate;


    @Transactional
    public DocumentResponseDTO uploadAndProcess(MultipartFile file, User user){
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        DocumentMetadata documentMetadata = DocumentMetadata
                .builder()
                .fileName(fileName)
                .contentType(contentType)
                .status(DocumentStatus.UPLOADING)
                .fileSize(file.getSize())
                .metadataCreatedAt(LocalDateTime.now())
                .user(user)
                .build();

        DocumentMetadata savedDocumentMetaData = documentMetadataRepository.save(documentMetadata);
        List<Document> parsedDocs = null;
        Integer chunksCreated = 0;

        try{
            // parse the file
            parsedDocs = parserService.parse(file);

            // ingest
            chunksCreated = ingestionService.ingest(savedDocumentMetaData, parsedDocs);

        } catch (DocumentProcessingException e) {
            log.info("Document metadata deleting due to fail processing");
            documentMetadataRepository.delete(documentMetadata);
            throw e;
        }

        return DocumentResponseDTO.builder()
                .id(savedDocumentMetaData.getId())
                .fileName(savedDocumentMetaData.getFileName())
                .fileSize(savedDocumentMetaData.getFileSize())
                .chunksCreated(chunksCreated)
                .status(savedDocumentMetaData.getStatus())
                .message("Document successfully processed and indexed")
                .userId(user.getId())
                .build();
    }

    public List<DocumentResponseDTO> uploadMultipleDocuments(@NonNull List<MultipartFile> files, User user){
        List<DocumentResponseDTO> responseDTOs = new ArrayList<>();

        for (MultipartFile file : files){
            DocumentResponseDTO result = uploadAndProcess(file, user);
            responseDTOs.add(result);
        }
        return responseDTOs;
    }

    public List<DocumentMetadataDTO> getAllDocumentsByUser(User user){
        List<DocumentMetadata> documents = documentMetadataRepository.findByUserOrderByMetadataCreatedAtDesc(user);
        return documents.stream()
                .map(documentMetadata -> modelMapper.map(documentMetadata, DocumentMetadataDTO.class))
                .collect(Collectors.toList());

    }

    public List<DocumentMetadataDTO> getAllDocuments(){
        List<DocumentMetadata> allDocuments = documentMetadataRepository.findAllOrderByMetadataCreatedAt();
        return allDocuments.stream()
                .map(documentMetadata -> modelMapper.map(documentMetadata, DocumentMetadataDTO.class))
                .collect(Collectors.toList());
    }

    public DocumentMetadataDTO getDocumentById(String id){
        DocumentMetadata documentMetadata = documentMetadataRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document with id " + id + " not found"));
        return modelMapper.map(documentMetadata, DocumentMetadataDTO.class);
    }

    @Transactional
    public void deleteDocument(String id){
        documentMetadataRepository.deleteById(id);
        try {
            String deleteVectorsSql = "DELETE FROM vector_store WHERE metadata->>'documentId' = ?";
            int deletedCount = jdbcTemplate.update(deleteVectorsSql, id);
            log.info("Deleted {} vector chunks for document id {} ", deletedCount, id);

        } catch (Exception e) {
            log.warn("cloud not delete vectors from vector store directly: {}", e.getMessage());
        }
    }


}
