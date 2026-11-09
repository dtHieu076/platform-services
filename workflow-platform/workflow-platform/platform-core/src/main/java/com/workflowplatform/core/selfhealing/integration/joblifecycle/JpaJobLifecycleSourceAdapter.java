package com.workflowplatform.core.selfhealing.integration.joblifecycle;

import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JpaJobLifecycleSourceAdapter implements JobLifecycleSourcePort {

    private final JobProjectionRepository jobs;
    private final ProcessInstanceRepository instances;

    @Override
    public List<FailedJobSignal> findFailedSince(UUID environmentId, Instant since) {
        if (environmentId == null || since == null)
            return List.of();

        Specification<JobProjectionEntity> spec = (root, cq, cb) -> cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), "failed"),
                cb.greaterThan(root.get("failedAt"), since),
                cb.or(
                        cb.isNull(root.get("retryRemaining")),
                        cb.lessThanOrEqualTo(root.get("retryRemaining"), 0)));

        List<JobProjectionEntity> failed = jobs.findAll(spec);
        log.info("job_lifecycle_find_failed env={} since={} found={}",
                environmentId, since, failed.size());
        if (failed.isEmpty())
            return List.of();

        Set<UUID> piIds = failed.stream()
                .map(JobProjectionEntity::getProcessInstanceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, ProcessInstanceEntity> piById = piIds.isEmpty()
                ? Map.of()
                : instances.findAllById(piIds).stream()
                        .collect(Collectors.toMap(ProcessInstanceEntity::getId, Function.identity()));

        return failed.stream().map(j -> toSignal(j, piById.get(j.getProcessInstanceId()))).toList();
    }

    private FailedJobSignal toSignal(JobProjectionEntity j, ProcessInstanceEntity pi) {
        return new FailedJobSignal(
                j.getZeebeKey(),
                j.getProcessInstanceId(),
                j.getProcessDefinitionId(),
                pi == null ? null : pi.getProcessVersion(),
                j.getElementId(),
                j.getTopicName(),
                j.getErrorCode(),
                j.getErrorMessage(),
                j.getRetryCount(),
                j.getRetryRemaining(),
                j.getFailedAt());
    }
}
