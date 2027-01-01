package com.spring.documentai.repository;

import com.spring.documentai.entity.DocumentMetadata;
import com.spring.documentai.entity.User;
import com.spring.documentai.enums.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, String> {

    @Query("SELECT d FROM DocumentMetadata d WHERE d.status = ?1")
    List<DocumentMetadata> findByStatus(DocumentStatus status);

    @Query("SELECT d FROM DocumentMetadata d ORDER BY d.metadataCreatedAt DESC")
    List<DocumentMetadata> findAllOrderByMetadataCreatedAt();

    @Query("SELECT d FROM DocumentMetadata d WHERE d.user = ?1 ORDER BY d.metadataCreatedAt DESC")
    List<DocumentMetadata> findByUserOrderByMetadataCreatedAtDesc(User user);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.id = ?1 AND d.user = ?2")
    Optional<DocumentMetadata> findByIdAndUser(String id, User user);

}
