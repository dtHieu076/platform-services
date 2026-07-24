package com.workflowplatform.core.processdefinition;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface TagMasterRepository extends JpaRepository<TagMasterEntity, UUID> {
    Optional<TagMasterEntity> findByName(String name);

    @Query("SELECT t FROM TagMasterEntity t WHERE CAST(:search AS string) IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')) ORDER BY t.name ASC")
    Page<TagMasterEntity> searchTags(@Param("search") String search, Pageable pageable);
}