package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.platform.entity.JobRecordEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRecordRepository extends JpaRepository<JobRecordEntity, UUID> {

  Optional<JobRecordEntity> findByZeebeJobKey(Long zeebeJobKey);

  List<JobRecordEntity> findByProcessInstanceIdOrderByCreatedAtAsc(UUID processInstanceId);

  List<JobRecordEntity> findByStateInAndWorkerIdAndUpdatedAtBefore(
      Collection<String> states, String workerId, Instant before);

  List<JobRecordEntity> findByStateInAndUpdatedAtBefore(Collection<String> states, Instant before);

  @Query(
      """
      SELECT j FROM JobRecordEntity j
      WHERE j.state IN :states
        AND j.updatedAt < :before
        AND j.processInstanceId IS NOT NULL
        AND EXISTS (
          SELECT 1 FROM ProcessInstanceEntity p
          WHERE p.id = j.processInstanceId
            AND p.environmentId = :envId
        )
      """)
  List<JobRecordEntity> findStaleJobsInEnv(
      @Param("envId") UUID envId,
      @Param("states") Collection<String> states,
      @Param("before") Instant before);

  @Query(
      value =
          """
          SELECT COUNT(*) FROM job_records
          WHERE element_id = :elementId
            AND state = 'COMPLETED'
            AND completed_at BETWEEN :from AND :to
          """,
      nativeQuery = true)
  Long countCompletedByElementAndWindow(
      @Param("elementId") String elementId, @Param("from") Instant from, @Param("to") Instant to);

  @Query(
      value =
          """
          SELECT COUNT(*) FROM job_records
          WHERE element_id = :elementId
            AND created_at BETWEEN :from AND :to
          """,
      nativeQuery = true)
  Long countTotalByElementAndWindow(
      @Param("elementId") String elementId, @Param("from") Instant from, @Param("to") Instant to);

  @Query(
      value =
          """
          SELECT COUNT(*) FROM job_records
          WHERE element_id = :elementId
            AND retry_count > 0
            AND created_at BETWEEN :from AND :to
          """,
      nativeQuery = true)
  Long countRetriedByElementAndWindow(
      @Param("elementId") String elementId, @Param("from") Instant from, @Param("to") Instant to);

  @Query(
      value =
          """
          SELECT AVG(EXTRACT(EPOCH FROM (activated_at - created_at)) * 1000)
          FROM job_records
          WHERE element_id = :elementId
            AND activated_at IS NOT NULL
            AND created_at BETWEEN :from AND :to
          """,
      nativeQuery = true)
  Double meanActivationLatencyMillis(
      @Param("elementId") String elementId, @Param("from") Instant from, @Param("to") Instant to);

  List<JobRecordEntity> findAllByZeebeJobKeyIn(java.util.Collection<Long> zeebeJobKeys);
}
