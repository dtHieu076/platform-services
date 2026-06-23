package com.reportplatform.core.job.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.reportplatform.core.job.entity.DeadLetterRecordEntity;
import java.util.Optional;
import java.util.UUID;

public interface DeadLetterRepository extends JpaRepository<DeadLetterRecordEntity, UUID> {

    Optional<DeadLetterRecordEntity> findByJobId(UUID jobId);

    @Query("SELECT dl FROM DeadLetterRecordEntity dl WHERE dl.status = :status")
    Page<DeadLetterRecordEntity> findByStatus(@Param("status") DeadLetterRecordEntity.DeadLetterStatus status,
            Pageable pageable);

    @Query("SELECT COUNT(dl) > 0 FROM DeadLetterRecordEntity dl WHERE dl.job.id = :jobId AND dl.status = 'PENDING_REVIEW'")
    boolean hasPendingReview(@Param("jobId") UUID jobId);
}
