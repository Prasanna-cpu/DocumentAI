package com.spring.documentai.dto;

import com.spring.documentai.enums.DocumentStatus;
import lombok.*;

import java.time.LocalDateTime;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DocumentMetadataDTO {
    private String id;
    private String filename;
    private String contentType;
    private Long fileSize;
    private Integer totalPages;
    private Integer totalChunks;
    private DocumentStatus status;
    private String errorMessage;
    private LocalDateTime metadataCreatedAt;
    private LocalDateTime metadataUpdatedAt;
}
