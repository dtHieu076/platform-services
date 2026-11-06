package com.workflowplatform.core.selfhealing.pipeline.detection.detector;

import com.workflowplatform.core.selfhealing.domain.entity.JobRecordEntity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.pipeline.detection.SignalDetector;
import com.workflowplatform.core.selfhealing.repository.JobRecordRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkerSilentDetector implements SignalDetector {

    private static final List<String> IN_FLIGHT_STATES = List.of("SENT", "RECEIVED");

    private final JobRecordRepository jobRecords;
    private final WorkerSessionSourcePort workers;
    private final ClockPort clock;

    @Value("${platform.selfhealing.silent.heartbeat-timeout-ms:120000}")
    private long heartbeatTimeoutMs;

    @Override
    public FailureType type() {
        return FailureType.WORKER_SILENT;
    }

    @Override
    public List<DetectionSignal> detect(UUID environmentId, Instant since) {
        Instant now = clock.now();
        Instant cutoff = now.minusMillis(heartbeatTimeoutMs);

        List<JobRecordEntity> stale = jobRecords.findStaleJobsInEnv(environmentId, IN_FLIGHT_STATES, cutoff)
                .stream()
                .filter(j -> j.getWorkerId() != null && !j.getWorkerId().isBlank())
                .toList();

        List<DetectionSignal> signals = new ArrayList<>();
        for (JobRecordEntity job : stale) {
            var active = workers.findByWorkerId(job.getWorkerId());
            boolean silent = active.isEmpty()
                    || active.get().lastHeartbeat().isBefore(cutoff);

            if (!silent)
                continue;
            if (job.getUpdatedAt().isBefore(since))
                continue;

            long silentForMs = Duration.between(job.getUpdatedAt(), now).toMillis();
            signals.add(
                    new DetectionSignal(
                            FailureType.WORKER_SILENT,
                            environmentId,
                            job.getProcessInstanceId(),
                            null,
                            null,
                            job.getElementId(),
                            job.getTopicName(),
                            "Worker " + job.getWorkerId() + " silent after " + silentForMs + "ms",
                            "WORKER_SILENT",
                            FailureSeverity.CRITICAL,
                            null,
                            Map.of(
                                    "workerId", job.getWorkerId(),
                                    "jobKey", job.getZeebeJobKey(),
                                    "state", job.getState(),
                                    "lastActivityAt", job.getUpdatedAt().toString(),
                                    "silentForMs", silentForMs),
                            job.getUpdatedAt()));
        }
        return signals;
    }
}
