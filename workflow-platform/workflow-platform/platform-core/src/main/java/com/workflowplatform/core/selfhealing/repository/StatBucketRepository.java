package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.StatBucketEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StatBucketRepository extends JpaRepository<StatBucketEntity, UUID> {

  Optional<StatBucketEntity>
      findByProcessDefinitionIdAndElementIdAndJobTypeAndBucketStartAndBucketDurationMinutes(
          UUID processDefinitionId,
          String elementId,
          String jobType,
          Instant bucketStart,
          int bucketDurationMinutes);

  Optional<StatBucketEntity>
      findTopByProcessDefinitionIdAndElementIdAndJobTypeOrderByBucketStartDesc(
          UUID processDefinitionId, String elementId, String jobType);

  long countByProcessDefinitionIdAndElementIdAndJobType(
      UUID processDefinitionId, String elementId, String jobType);

  List<StatBucketEntity>
      findByProcessDefinitionIdAndElementIdAndJobTypeAndBucketStartBetweenOrderByBucketStartAsc(
          UUID processDefinitionId, String elementId, String jobType, Instant from, Instant to);

  /**
   * Query overlap: lấy bucket giao với window [from, to], CHỈ gồm bucket đã hoàn thành (bucketStart
   * + duration ≤ to) để tránh đọc partial bucket đang fill. Fix bug #2 — trước đây dùng BETWEEN
   * bucketStart nên window 15 phút với bucket 60 phút bị rỗng 75% lần chạy.
   */
  @Query(
      value =
          """
          SELECT * FROM stat_buckets
          WHERE process_definition_id = :pdId
            AND element_id = :elementId
            AND job_type = :jobType
            AND bucket_start < :to
            AND bucket_start > :fromEarliest
            AND bucket_start + (bucket_duration_minutes * INTERVAL '1 minute') <= :to
          ORDER BY bucket_start ASC
          """,
      nativeQuery = true)
  List<StatBucketEntity> findOverlappingCompleteBuckets(
      @Param("pdId") UUID pdId,
      @Param("elementId") String elementId,
      @Param("jobType") String jobType,
      @Param("to") java.time.Instant to,
      @Param("fromEarliest") java.time.Instant fromEarliest);

  /**
   * Aggregate watchlist — 1 query duy nhất cho toàn bộ element trong env. Trả mỗi (pd, element,
   * jobType) với count + first/last bucket_start. JOIN process_definitions để lấy env + process
   * info.
   */
  @Query(
      value =
          """
          SELECT sb.process_definition_id,
                 pd.bpmn_process_id,
                 pd.name,
                 sb.element_id,
                 NULL::varchar AS element_name,
                 sb.job_type,
                 COUNT(*) AS bucket_count,
                 MIN(sb.bucket_start) AS first_bucket,
                 MAX(sb.bucket_start) AS last_bucket
          FROM stat_buckets sb
          JOIN process_definitions pd ON pd.id = sb.process_definition_id
          WHERE pd.environment_id = :envId
          GROUP BY sb.process_definition_id, pd.bpmn_process_id, pd.name,
                   sb.element_id, sb.job_type
          ORDER BY pd.bpmn_process_id, sb.element_id, sb.job_type
          LIMIT 500
          """,
      nativeQuery = true)
  List<Object[]> aggregateWatchedElements(@Param("envId") UUID envId);
}
