package com.reportplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RetryAttemptRepository extends JpaRepository<RetryAttemptEntity, UUID> {

    @Modifying
    @Query("DELETE FROM RetryAttemptEntity ra WHERE ra.job.id = :jobId AND ra.attemptType = :type")
    void resetCounter(@Param("jobId") UUID jobId, @Param("type") RetryAttemptEntity.AttemptType type);
}
