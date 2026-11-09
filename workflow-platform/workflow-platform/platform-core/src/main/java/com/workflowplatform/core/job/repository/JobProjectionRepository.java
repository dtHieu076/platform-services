package com.workflowplatform.core.job.repository;

import com.workflowplatform.core.integration.integration.port.ServiceJobPort;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobProjectionRepository
        extends JpaRepository<JobProjectionEntity, Long>,
        JpaSpecificationExecutor<JobProjectionEntity> {

    // ============================================================
    // BASIC LOOKUP
    // ============================================================

    Optional<JobProjectionEntity> findByZeebeKey(Long zeebeKey);

    List<JobProjectionEntity> findByEnvironmentIdAndZeebeKeyIn(
            UUID environmentId, Collection<Long> zeebeKeys);

    // ============================================================
    // SERVICE LOOKUP — dùng bởi ServiceJobLookupAdapter
    // ============================================================

    long countByLockedByServiceIdAndStatus(UUID serviceId, String status);

    long countByLockedByServiceIdAndStatusAndCompletedAtAfter(
            UUID serviceId, String status, Instant since);

    List<JobProjectionEntity> findByLockedByServiceIdAndStatusAndCompletedAtAfterOrderByCompletedAtDesc(
            UUID serviceId, String status, Instant since, Pageable pageable);

    // ============================================================
    // METRICS AGGREGATION — dùng bởi ServiceMetricsAggregationAdapter
    // ============================================================

    @Query(value = """
            SELECT
              j.locked_by_service_id             AS serviceId,
              COUNT(*)                           AS total,
              COUNT(*) FILTER (WHERE j.status = 'completed') AS completed,
              COUNT(*) FILTER (WHERE j.status = 'failed')    AS failed,
              COALESCE(AVG(j.processing_duration_ms), 0)     AS avgDurationMs,
              COALESCE(
                PERCENTILE_CONT(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms),
                0)                                            AS p95DurationMs,
              COALESCE(SUM(j.retry_count), 0)                 AS retriesTotal,
              COUNT(*) FILTER (WHERE j.status = 'incident')   AS incidents
            FROM job_projection j
            WHERE j.completed_at IS NOT NULL
              AND j.completed_at >= :from
              AND j.completed_at < :to
              AND j.locked_by_service_id IS NOT NULL
            GROUP BY j.locked_by_service_id
            """, nativeQuery = true)
    List<Object[]> aggregateServiceMetrics(@Param("from") Instant from, @Param("to") Instant to);

    @Query(value = """
            SELECT
              COUNT(*)                           AS total,
              COUNT(*) FILTER (WHERE j.status = 'completed') AS completed,
              COUNT(*) FILTER (WHERE j.status = 'failed')    AS failed,
              COALESCE(AVG(j.processing_duration_ms), 0)     AS avgDurationMs,
              COALESCE(
                PERCENTILE_CONT(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms),
                0)                                            AS p95DurationMs,
              COALESCE(SUM(j.retry_count), 0)                 AS retriesTotal,
              COUNT(*) FILTER (WHERE j.status = 'incident')   AS incidents
            FROM job_projection j
            WHERE j.locked_by_service_id = :serviceId
              AND j.completed_at IS NOT NULL
              AND j.completed_at >= :from
              AND j.completed_at < :to
            """, nativeQuery = true)
    List<Object[]> aggregateServiceMetricsForService(
            @Param("serviceId") UUID serviceId, @Param("from") Instant from, @Param("to") Instant to);

    // ============================================================
    // LIVE-STATS AGGREGATION — dùng bởi ServiceQueryServiceImpl.liveStats()
    // ============================================================

    /**
     * Tổng hợp 24h cho một service.
     *
     * <p>Alias cột phải khớp getter của interface projection: {@code completed}, {@code failed},
     * {@code averageDurationMs}.
     */
    @Query(value = """
            SELECT
              COUNT(*) FILTER (WHERE j.status = 'completed') AS completed,
              COUNT(*) FILTER (WHERE j.status = 'failed')    AS failed,
              COALESCE(AVG(j.processing_duration_ms), 0)     AS "averageDurationMs"
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.locked_by_service_id = :serviceId
              AND j.completed_at >= :since
            """, nativeQuery = true)
    ServiceJobPort.ServiceJobSummaryProjection summary24hForService(
            @Param("environmentId") UUID environmentId,
            @Param("serviceId") UUID serviceId,
            @Param("since") Instant since);

    /**
     * Số job pending theo topic.
     *
     * <p>Trả mảng Object[]: [0]=topicName (String), [1]=count (Number)
     */
    @Query(value = """
            SELECT j.topic_name, COUNT(*)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'pending'
              AND j.topic_name IN (:topicNames)
            GROUP BY j.topic_name
            """, nativeQuery = true)
    List<Object[]> countPendingByTopicNames(
            @Param("environmentId") UUID environmentId, @Param("topicNames") List<String> topicNames);

    /** Thời điểm tạo của job pending cũ nhất trong danh sách topic. */
    @Query(value = """
            SELECT MIN(j.created_at)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'pending'
              AND j.topic_name IN (:topicNames)
            """, nativeQuery = true)
    Instant findOldestPendingCreatedAt(
            @Param("environmentId") UUID environmentId, @Param("topicNames") List<String> topicNames);

    /**
     * Thời điểm bắt đầu xử lý lâu nhất theo từng worker (dùng để tính "running since").
     *
     * <p>Trả mảng Object[]: [0]=workerInstanceId (String), [1]=minLockedAt (Instant)
     */
    @Query(value = """
            SELECT j.worker_instance_id, MIN(j.locked_at)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.locked_by_service_id = :serviceId
              AND j.worker_instance_id IN (:workerIds)
              AND j.status = 'locked'
            GROUP BY j.worker_instance_id
            """, nativeQuery = true)
    List<Object[]> findOldestActiveByWorker(
            @Param("environmentId") UUID environmentId,
            @Param("serviceId") UUID serviceId,
            @Param("workerIds") List<String> workerIds);

    /**
     * Metrics 60s theo worker.
     *
     * <p>Trả mảng Object[]: [0]=workerInstanceId, [1]=completed, [2]=failed, [3]=avgDurationMs
     * (Double), [4]=p95DurationMs (Double, do PERCENTILE_CONT trả về double)
     */
    @Query(value = """
            SELECT
              j.worker_instance_id                           AS workerInstanceId,
              COUNT(*) FILTER (WHERE j.status = 'completed') AS completed,
              COUNT(*) FILTER (WHERE j.status = 'failed')    AS failed,
              COALESCE(AVG(j.processing_duration_ms), 0)     AS avgDurationMs,
              PERCENTILE_CONT(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms)
                                                             AS p95DurationMs
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.locked_by_service_id = :serviceId
              AND j.worker_instance_id IN (:workerIds)
              AND j.completed_at >= :since
            GROUP BY j.worker_instance_id
            """, nativeQuery = true)
    List<Object[]> aggregateWorkerMetricsSince(
            @Param("environmentId") UUID environmentId,
            @Param("serviceId") UUID serviceId,
            @Param("workerIds") List<String> workerIds,
            @Param("since") Instant since);

    /**
     * Số job completed theo topic kể từ mốc thời gian.
     *
     * <p>Trả mảng Object[]: [0]=topicName, [1]=count
     */
    @Query(value = """
            SELECT j.topic_name, COUNT(*)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'completed'
              AND j.topic_name IN (:topicNames)
              AND j.completed_at >= :since
            GROUP BY j.topic_name
            """, nativeQuery = true)
    List<Object[]> countCompletedByTopicSince(
            @Param("environmentId") UUID environmentId,
            @Param("topicNames") List<String> topicNames,
            @Param("since") Instant since);

    /**
     * Số job failed theo topic kể từ mốc thời gian.
     *
     * <p>Trả mảng Object[]: [0]=topicName, [1]=count
     */
    @Query(value = """
            SELECT j.topic_name, COUNT(*)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'failed'
              AND j.topic_name IN (:topicNames)
              AND j.completed_at >= :since
            GROUP BY j.topic_name
            """, nativeQuery = true)
    List<Object[]> countFailedByTopicSince(
            @Param("environmentId") UUID environmentId,
            @Param("topicNames") List<String> topicNames,
            @Param("since") Instant since);

    /**
     * Thời lượng xử lý trung bình theo topic kể từ mốc thời gian.
     *
     * <p>Trả mảng Object[]: [0]=topicName, [1]=avgDurationMs (Double)
     */
    @Query(value = """
            SELECT j.topic_name, AVG(j.processing_duration_ms)
            FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'completed'
              AND j.topic_name IN (:topicNames)
              AND j.completed_at >= :since
            GROUP BY j.topic_name
            """, nativeQuery = true)
    List<Object[]> avgDurationByTopicSince(
            @Param("environmentId") UUID environmentId,
            @Param("topicNames") List<String> topicNames,
            @Param("since") Instant since);

    // ============================================================
    // PROCESS-INSTANCE LOOKUP — dùng bởi processinstance module
    // ============================================================

    List<JobProjectionEntity> findByProcessInstanceIdAndStatusIn(
            UUID processInstanceId, Collection<String> statuses);

    // ============================================================
    // PROJECTION WRITE — upsert từ ProjectionWorker
    // ============================================================

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO job_projection (
              zeebe_key, intent, status, worker, worker_instance_id,
              locked_by_service_id, locked_by_service_name, lock_expiry_time,
              retries, retry_count, retry_remaining,
              error_code, error_message, error_details,
              process_instance_key, process_instance_id, process_key, business_key,
              process_definition_id, element_instance_key, element_id, element_name,
              topic_id, topic_name, bpmn_process_id,
              created_at, activated_at, completed_at, failed_at, canceled_at,
              processing_duration_ms, variables, environment_id, updated_at
            ) VALUES (
              :zeebeKey, :intent, :status, :worker, :workerInstanceId,
              :lockedByServiceId, :lockedByServiceName, :lockExpiryTime,
              :retries, :retryCount, :retryRemaining,
              :errorCode, :errorMessage, :errorDetails,
              :processInstanceKey, :processInstanceId, :processKey, :businessKey,
              :processDefinitionId, :elementInstanceKey, :elementId, :elementName,
              :topicId, :topicName, :bpmnProcessId,
              :createdAt, :activatedAt, :completedAt, :failedAt, :canceledAt,
              :processingDurationMs, CAST(:variables AS jsonb), :environmentId, now()
            )
            ON CONFLICT (zeebe_key) DO UPDATE SET
              intent                 = EXCLUDED.intent,
              status                 = EXCLUDED.status,
              worker                 = EXCLUDED.worker,
              worker_instance_id     = EXCLUDED.worker_instance_id,
              lock_expiry_time       = EXCLUDED.lock_expiry_time,
              retries                = EXCLUDED.retries,
              retry_count            = EXCLUDED.retry_count,
              retry_remaining        = EXCLUDED.retry_remaining,
              error_code             = EXCLUDED.error_code,
              error_message          = EXCLUDED.error_message,
              error_details          = EXCLUDED.error_details,
              process_instance_key   = EXCLUDED.process_instance_key,
              process_instance_id    = EXCLUDED.process_instance_id,
              process_key            = EXCLUDED.process_key,
              business_key           = EXCLUDED.business_key,
              process_definition_id  = EXCLUDED.process_definition_id,
              element_instance_key   = EXCLUDED.element_instance_key,
              element_id             = EXCLUDED.element_id,
              element_name           = EXCLUDED.element_name,
              topic_id               = EXCLUDED.topic_id,
              topic_name             = EXCLUDED.topic_name,
              bpmn_process_id        = EXCLUDED.bpmn_process_id,
              activated_at           = COALESCE(EXCLUDED.activated_at, job_projection.activated_at),
              completed_at           = COALESCE(EXCLUDED.completed_at, job_projection.completed_at),
              failed_at              = COALESCE(EXCLUDED.failed_at, job_projection.failed_at),
              canceled_at            = COALESCE(EXCLUDED.canceled_at, job_projection.canceled_at),
              processing_duration_ms = EXCLUDED.processing_duration_ms,
              variables              = EXCLUDED.variables,
              updated_at             = now()
            """)
    void upsert(
            @Param("zeebeKey") Long zeebeKey,
            @Param("intent") String intent,
            @Param("status") String status,
            @Param("worker") String worker,
            @Param("workerInstanceId") String workerInstanceId,
            @Param("lockedByServiceId") UUID lockedByServiceId,
            @Param("lockedByServiceName") String lockedByServiceName,
            @Param("lockExpiryTime") Instant lockExpiryTime,
            @Param("retries") Integer retries,
            @Param("retryCount") Integer retryCount,
            @Param("retryRemaining") Integer retryRemaining,
            @Param("errorCode") String errorCode,
            @Param("errorMessage") String errorMessage,
            @Param("errorDetails") String errorDetails,
            @Param("processInstanceKey") Long processInstanceKey,
            @Param("processInstanceId") UUID processInstanceId,
            @Param("processKey") String processKey,
            @Param("businessKey") String businessKey,
            @Param("processDefinitionId") UUID processDefinitionId,
            @Param("elementInstanceKey") Long elementInstanceKey,
            @Param("elementId") String elementId,
            @Param("elementName") String elementName,
            @Param("topicId") UUID topicId,
            @Param("topicName") String topicName,
            @Param("bpmnProcessId") String bpmnProcessId,
            @Param("createdAt") Instant createdAt,
            @Param("activatedAt") Instant activatedAt,
            @Param("completedAt") Instant completedAt,
            @Param("failedAt") Instant failedAt,
            @Param("canceledAt") Instant canceledAt,
            @Param("processingDurationMs") Integer processingDurationMs,
            @Param("variables") String variables,
            @Param("environmentId") UUID environmentId);

    @Query(value = """
            SELECT j.process_definition_id,
                   j.element_id,
                   j.topic_name,
                   COUNT(*),
                   COUNT(*) FILTER (WHERE j.status = 'failed'),
                   PERCENTILE_CONT(0.50) WITHIN GROUP (ORDER BY j.processing_duration_ms),
                   PERCENTILE_CONT(0.95) WITHIN GROUP (ORDER BY j.processing_duration_ms),
                   PERCENTILE_CONT(0.99) WITHIN GROUP (ORDER BY j.processing_duration_ms),
                   COALESCE(AVG(j.processing_duration_ms), 0)
            FROM job_projection j
            WHERE j.completed_at IS NOT NULL
              AND j.completed_at >= :from
              AND j.completed_at < :to
              AND j.process_definition_id IS NOT NULL
              AND j.element_id IS NOT NULL
              AND j.topic_name IS NOT NULL
            GROUP BY j.process_definition_id, j.element_id, j.topic_name
            """, nativeQuery = true)
    List<Object[]> aggregateByProcessElementTopic(
            @Param("from") Instant from, @Param("to") Instant to);

    @Query(value = """
            SELECT * FROM job_projection j
            WHERE j.environment_id = :environmentId
              AND j.status = 'completed'
              AND j.element_id = :elementId
              AND j.topic_name = :topicName
            ORDER BY j.completed_at DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<JobProjectionEntity> findTopSuccessSample(
            @Param("environmentId") UUID environmentId,
            @Param("elementId") String elementId,
            @Param("topicName") String topicName);
}
