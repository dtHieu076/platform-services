package com.reportplatform.core.incomingdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.reportplatform.core.job.entity.ReportJobEntity;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IncomingDataRepository extends JpaRepository<IncomingDataEntity, UUID> {

    Optional<IncomingDataEntity> findByCorrelationId(String correlationId);

    @Query("SELECT id FROM IncomingDataEntity id WHERE id.tenant.id = :tenantId " +
            "AND id.correlationId = :correlationId AND id.claimedByJob IS NULL " +
            "AND id.expiresAt > CURRENT_TIMESTAMP")
    Optional<IncomingDataEntity> findWaitingByCorrelationId(
            @Param("tenantId") UUID tenantId,
            @Param("correlationId") String correlationId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE IncomingDataEntity id SET id.claimedByJob = :job WHERE id.id = :dataId")
    void markResolved(@Param("dataId") UUID dataId, @Param("job") ReportJobEntity job);

    // CHANGED: int trả về số dòng bị xoá, để scheduler log đúng số lượng.
    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.claimedByJob IS NULL AND id.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);

    // CHANGED: int trả về số dòng bị xoá, để scheduler log đúng số lượng.
    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.claimedByJob IS NOT NULL AND id.claimedByJob.completedAt < :cutoff")
    int deleteClaimedOlderThan(@Param("cutoff") Instant cutoff);
}