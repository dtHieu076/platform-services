package com.reportplatform.core.incomingdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.reportplatform.core.job.ReportJobEntity;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IncomingDataRepository extends JpaRepository<IncomingDataEntity, UUID> {

    Optional<IncomingDataEntity> findByCorrelationId(String correlationId);

    @Query("SELECT id FROM IncomingDataEntity id WHERE id.correlationId = :correlationId AND id.claimedByJob IS NULL AND id.expiresAt > CURRENT_TIMESTAMP")
    Optional<IncomingDataEntity> findWaitingByCorrelationId(@Param("correlationId") String correlationId);

    @Modifying
    @Query("UPDATE IncomingDataEntity id SET id.claimedByJob = :job WHERE id.id = :dataId")
    void markResolved(@Param("dataId") UUID dataId, @Param("job") ReportJobEntity job);

    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.expiresAt < :now")
    void deleteExpired(@Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.claimedByJob IS NOT NULL AND id.claimedByJob.completedAt < :cutoff")
    void deleteClaimedOlderThan(@Param("cutoff") Instant cutoff);
}
