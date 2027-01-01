package com.spring.documentai.service;


import com.spring.documentai.config.AppProperties;
import com.spring.documentai.entity.DocumentMetadata;
import com.spring.documentai.enums.DocumentStatus;
import com.spring.documentai.exception.DocumentProcessingException;
import com.spring.documentai.repository.DocumentMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = {Exception.class, RuntimeException.class, DocumentProcessingException.class})
@Slf4j
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final DocumentMetadataRepository documentMetadataRepository;
    private final AppProperties appProperties;

    public Integer ingest(DocumentMetadata metadata, List<Document> parsedDocs) {
        // TODO : implement ingest()
        log.info("Ingesting document [id={}, name={}, pages={}]", metadata.getId(),metadata.getFileName(), metadata.getFileSize());

        try{
            metadata.setStatus(DocumentStatus.PROCESSING);
            metadata.setTotalPages(parsedDocs.size());

            //1) Text Chunking with TokenTextSplitter

            TokenTextSplitter tokenTextSplitter = TokenTextSplitter.builder()
                    .withChunkSize(appProperties.getRag().getChunkSize())
                    .withMinChunkSizeChars(appProperties.getRag().getMinChunkSizeChars())
                    .withMinChunkSizeChars(appProperties.getRag().getMinChunkLengthToEmbed())
                    .withMaxNumChunks(appProperties.getRag().getMaxNumChunks())
                    .withKeepSeparator(true)
                    .build();

            List<Document> chunks = tokenTextSplitter.apply(parsedDocs);
            if(chunks.isEmpty()){
                metadata.setStatus(DocumentStatus.FAILED);
                metadata.setErrorMessage("Doc is empty or unchunkable");
                documentMetadataRepository.save(metadata);
                return 0;
            }

            //2) Metadata enrichment on Chunks
            List<Document> enrichedChunks = new ArrayList<>();
            for(int i = 0; i < chunks.size(); i++){
                Document chunk = chunks.get(i);
                Map<String, Object> enrichedMetadata = new HashMap<>(chunk.getMetadata());
                enrichedMetadata.put("documentId", metadata.getId());
                enrichedMetadata.put("fileName", metadata.getFileName());
                enrichedMetadata.put("chunkIndex", i);
                enrichedMetadata.put("contentType",metadata.getContentType());
                enrichedMetadata.put("userId", metadata.getUser().getId());

                Object pageNumber = chunk.getMetadata().get("page_number");
                if (pageNumber == null) {
                    pageNumber = chunk.getMetadata().get("pageNumber");

                }

                if (pageNumber != null) {
                    enrichedMetadata.put("pageNumber", pageNumber);
                }
                Document enrichedDoc = new Document(chunk.getText(), enrichedMetadata);
                enrichedChunks.add(enrichedDoc);
            }

            //3) Add the enriched chunks to PgVector Store
            log.info("Writing {} vector chunks to PgVectorStore for document: {}", enrichedChunks.size(), metadata.getFileName());
            vectorStore.add(enrichedChunks);

            //4) Update Document Status to Indexed , and save the metadata into DB / Persistence
            metadata.setStatus(DocumentStatus.INDEXED);
            metadata.setTotalPages(enrichedChunks.size());
            metadata.setErrorMessage(null);
            documentMetadataRepository.save(metadata);
            log.info("Successfully indexed document [id={}, name={}, chunks={}]", metadata.getId(), metadata.getFileName(), enrichedChunks.size());
            return enrichedChunks.size();
        }
        catch (Exception e){
            log.error("Error while ingesting document [id={}, name={}]", metadata.getId(),metadata.getFileName(), e);
            metadata.setStatus(DocumentStatus.FAILED);
            metadata.setErrorMessage(e.getMessage());
            documentMetadataRepository.save(metadata);
            throw new DocumentProcessingException("Failed to index document: " + e.getMessage(), e);
        }

    }
}
