package com.workflowplatform.core.job.repository;

import com.workflowplatform.core.job.entity.JobEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository
    extends JpaRepository<JobEntity, UUID>, JpaSpecificationExecutor<JobEntity> {

  List<JobEntity> findByEnvironmentIdAndIdIn(UUID environmentId, Collection<UUID> ids);

  @Query(
      "select j from JobEntity j where j.processInstanceId = :instanceId "
          + "and j.status in :statuses")
  List<JobEntity> findByProcessInstanceIdAndStatusIn(
      @Param("instanceId") UUID instanceId, @Param("statuses") Collection<String> statuses);

  Optional<JobEntity> findByZeebeJobKey(Long zeebeJobKey);

  long countByLockedByServiceIdAndStatus(UUID serviceId, String status);

  long countByLockedByServiceIdAndStatusAndCompletedAtAfter(
      UUID serviceId, String status, Instant completedAt);

  List<JobEntity> findByLockedByServiceIdAndStatusAndCompletedAtAfterOrderByCompletedAtDesc(
      UUID serviceId, String status, Instant completedAt, Pageable pageable);

  @Query(
      value =
          """
          SELECT
              j.locked_by_service_id                             AS service_id,
              COUNT(*)                                           AS total_jobs,
              COUNT(*) FILTER (WHERE j.status = 'completed')     AS success_count,
              COUNT(*) FILTER (WHERE j.status = 'failed')        AS failure_count,
              PERCENTILE_DISC(0.5)  WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p50_ms,
              PERCENTILE_DISC(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p95_ms,
              PERCENTILE_DISC(0.99) WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p99_ms,
              AVG(j.processing_duration_ms)::int                 AS avg_ms
          FROM jobs j
          WHERE j.locked_by_service_id IS NOT NULL
            AND j.status IN ('completed', 'failed')
            AND j.completed_at >= :from
            AND j.completed_at < :to
            AND j.processing_duration_ms IS NOT NULL
          GROUP BY j.locked_by_service_id
          """,
      nativeQuery = true)
  List<Object[]> aggregateServiceMetrics(@Param("from") Instant from, @Param("to") Instant to);

  @Query(
      "SELECT j.topicName, COUNT(j) FROM JobEntity j "
          + "WHERE j.environmentId = :envId "
          + "AND j.topicName IN :topicNames "
          + "AND j.status = 'pending' "
          + "GROUP BY j.topicName")
  List<Object[]> countPendingByTopicNames(
      @Param("envId") UUID envId, @Param("topicNames") Collection<String> topicNames);

  @Query(
      """
      SELECT j.topicName, COUNT(j)
      FROM JobEntity j
      WHERE j.environmentId = :envId
        AND j.topicName IN :topicNames
        AND j.status = 'completed'
        AND j.completedAt IS NOT NULL
        AND j.completedAt >= :since
      GROUP BY j.topicName
      """)
  List<Object[]> countCompletedByTopicSince(
      @Param("envId") UUID environmentId,
      @Param("topicNames") Collection<String> topicNames,
      @Param("since") Instant since);

  @Query(
      "SELECT j.topicName, AVG(j.processingDurationMs) FROM JobEntity j "
          + "WHERE j.environmentId = :envId "
          + "AND j.topicName IN :topicNames "
          + "AND j.completedAt IS NOT NULL "
          + "AND j.completedAt >= :since "
          + "GROUP BY j.topicName")
  List<Object[]> avgDurationByTopicSince(
      @Param("envId") UUID envId,
      @Param("topicNames") Collection<String> topicNames,
      @Param("since") Instant since);

  @Query(
      """
      SELECT
          SUM(CASE WHEN j.status = 'completed' THEN 1 ELSE 0 END) AS completed,
          SUM(CASE WHEN j.status = 'failed' THEN 1 ELSE 0 END) AS failed,
          AVG(CASE WHEN j.processingDurationMs IS NOT NULL
                   THEN j.processingDurationMs END) AS averageDurationMs
      FROM JobEntity j
      WHERE j.environmentId = :envId
        AND j.lockedByServiceId = :serviceId
        AND j.completedAt IS NOT NULL
        AND j.completedAt >= :since
      """)
  ServiceJobSummaryProjection summary24hForService(
      @Param("envId") UUID envId,
      @Param("serviceId") UUID serviceId,
      @Param("since") Instant since);

  interface ServiceJobSummaryProjection {

    Long getCompleted();

    Long getFailed();

    Double getAverageDurationMs();
  }

  @Query(
      """
      SELECT MIN(j.createdAt)
      FROM JobEntity j
      WHERE j.environmentId = :envId
        AND j.topicName IN :topicNames
        AND j.status = 'pending'
      """)
  Instant findOldestPendingCreatedAt(
      @Param("envId") UUID environmentId, @Param("topicNames") Collection<String> topicNames);

  @Query(
      """
      SELECT j.workerInstanceId, MIN(j.lockedAt)
      FROM JobEntity j
      WHERE j.environmentId = :envId
        AND j.lockedByServiceId = :serviceId
        AND j.workerInstanceId IN :workerIds
        AND j.status = 'locked'
        AND j.lockedAt IS NOT NULL
      GROUP BY j.workerInstanceId
      """)
  List<Object[]> findOldestActiveByWorker(
      @Param("envId") UUID environmentId,
      @Param("serviceId") UUID serviceId,
      @Param("workerIds") Collection<String> workerIds);

  @Query(
      value =
          """
          SELECT
              j.worker_instance_id AS worker_id,
              COUNT(*) FILTER (
                  WHERE j.status = 'completed'
              ) AS completed_60s,
              COUNT(*) FILTER (
                  WHERE j.status = 'failed'
              ) AS failed_60s,
              AVG(j.processing_duration_ms)
                  FILTER (
                      WHERE j.processing_duration_ms IS NOT NULL
                  ) AS avg_duration_ms,
              PERCENTILE_DISC(0.95)
                  WITHIN GROUP (
                      ORDER BY j.processing_duration_ms
                  )
                  FILTER (
                      WHERE j.processing_duration_ms IS NOT NULL
                  ) AS p95_duration_ms
          FROM jobs j
          WHERE j.environment_id = :envId
            AND j.locked_by_service_id = :serviceId
            AND j.worker_instance_id IN (:workerIds)
            AND j.completed_at >= :since
            AND j.status IN ('completed', 'failed')
          GROUP BY j.worker_instance_id
          """,
      nativeQuery = true)
  List<Object[]> aggregateWorkerMetricsSince(
      @Param("envId") UUID environmentId,
      @Param("serviceId") UUID serviceId,
      @Param("workerIds") Collection<String> workerIds,
      @Param("since") Instant since);

  @Query(
      """
      SELECT j.topicName, COUNT(j)
      FROM JobEntity j
      WHERE j.environmentId = :envId
        AND j.topicName IN :topicNames
        AND j.status = 'failed'
        AND j.completedAt IS NOT NULL
        AND j.completedAt >= :since
      GROUP BY j.topicName
      """)
  List<Object[]> countFailedByTopicSince(
      @Param("envId") UUID environmentId,
      @Param("topicNames") Collection<String> topicNames,
      @Param("since") Instant since);

  @Query(
      value =
          """
          SELECT
              COUNT(*)                                           AS total_jobs,
              COUNT(*) FILTER (WHERE j.status = 'completed')     AS success_count,
              COUNT(*) FILTER (WHERE j.status = 'failed')        AS failure_count,
              PERCENTILE_DISC(0.5)  WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p50_ms,
              PERCENTILE_DISC(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p95_ms,
              PERCENTILE_DISC(0.99) WITHIN GROUP (ORDER BY j.processing_duration_ms) AS p99_ms,
              AVG(j.processing_duration_ms)::int                 AS avg_ms
          FROM jobs j
          WHERE j.locked_by_service_id = :serviceId
            AND j.status IN ('completed', 'failed')
            AND j.completed_at >= :from
            AND j.completed_at < :to
            AND j.processing_duration_ms IS NOT NULL
          """,
      nativeQuery = true)
  List<Object[]> aggregateServiceMetricsForService(
      @Param("serviceId") UUID serviceId, @Param("from") Instant from, @Param("to") Instant to);
}
