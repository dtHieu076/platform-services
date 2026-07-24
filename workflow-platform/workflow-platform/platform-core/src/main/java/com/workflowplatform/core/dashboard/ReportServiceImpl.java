package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.dashboard.dto.ExportReportRequest;
import com.workflowplatform.core.dashboard.dto.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.ServicePerformanceResponse;
import com.workflowplatform.core.incident.IncidentRepository;
import com.workflowplatform.core.infrastructure.report.ReportFileGenerator;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.job.JobRepository;
import com.workflowplatform.core.processinstance.ProcessInstanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for compiling performance reports and processing
 * history export.
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

        private static final long EXPORT_ASYNC_THRESHOLD = 10_000;

        private final ProcessInstanceRepository processInstanceRepository;
        private final IncidentRepository incidentRepository;
        private final JobRepository jobRepository;
        private final BackgroundJobRepository backgroundJobRepository;

        private final EnvironmentResolver environmentResolver;
        private final AuthContextService authContextService;
        private final ReportFileGenerator reportFileGenerator;

        @Override
        public List<ProcessPerformanceResponse> getProcessPerformance(String environment, UUID processDefinitionId,
                        Instant from, Instant to) {
                // Step 1: Resolve the environment context and establish the default time range
                // (last 30 days)
                UUID environmentId = environmentResolver.resolve(environment);
                Instant effectiveFrom = from == null ? Instant.now().minus(30, java.time.temporal.ChronoUnit.DAYS)
                                : from;
                Instant effectiveTo = to == null ? Instant.now() : to;

                // Step 2: Query and compute process performance trend datasets
                return processInstanceRepository.computeProcessPerformance(environmentId, processDefinitionId,
                                effectiveFrom,
                                effectiveTo);
        }

        @Override
        public List<ServicePerformanceResponse> getServicePerformance(String environment, Instant from,
                        Instant to) {
                // Step 1: Resolve the environment context and establish the default time range
                // (last 7 days)
                UUID environmentId = environmentResolver.resolve(environment);
                Instant effectiveFrom = from == null ? Instant.now().minus(7, java.time.temporal.ChronoUnit.DAYS) : from;
                Instant effectiveTo = to == null ? Instant.now() : to;

                // Step 2: Query and fetch aggregated service-specific execution statistics
                return jobRepository.computeServicePerformance(environmentId, effectiveFrom, effectiveTo);
        }

        @Override
        @Transactional
        public Map<String, Object> export(String environment, ExportReportRequest request) {
                // Step 1: Resolve the environment context and evaluate row count in target
                // scope
                UUID environmentId = environmentResolver.resolve(environment);
                long estimatedRows = countRowsForScope(environmentId, request);
                var currentUser = authContextService.requireCurrentUser();

                if (estimatedRows > EXPORT_ASYNC_THRESHOLD) {
                        // Step 2a: Async processing branch - Instantiate and enqueue a background job
                        BackgroundJobEntity job = new BackgroundJobEntity();
                        job.setJobType("report_export");
                        job.setStatus("queued");

                        // Step 2.1: Assign direct map payload directly to support JSONB structure
                        job.setPayload(Map.of(
                                        "environmentId", environmentId.toString(),
                                        "scope", request.getScope(),
                                        "processDefinitionId",
                                        request.getProcessDefinitionId() != null
                                                        ? request.getProcessDefinitionId().toString()
                                                        : "",
                                        "from", request.getFrom() != null ? request.getFrom().toString() : "",
                                        "to", request.getTo() != null ? request.getTo().toString() : ""));

                        job.setCreatedBy(currentUser.getId());
                        job.setCreatedAt(Instant.now());
                        backgroundJobRepository.save(job);

                        return Map.of("jobId", job.getId(), "status", "queued", "estimatedRows", estimatedRows);
                }

                // Step 2b: Sync processing branch - Extract matching records and construct the
                // file on-demand
                List<Map<String, Object>> rows = fetchRowsForScope(environmentId, request);
                String filePath = reportFileGenerator.generateCsv(request.getScope(), rows);

                return Map.of("status", "completed", "filePath", filePath, "rowCount", rows.size());
        }

        private long countRowsForScope(UUID environmentId, ExportReportRequest request) {
                // Step 1: Query and aggregate record counts matching the request filters
                return switch (request.getScope()) {
                        case "instances" -> processInstanceRepository.countForExport(environmentId,
                                        request.getProcessDefinitionId(), request.getFrom(), request.getTo());
                        case "incidents" ->
                                incidentRepository.countForExport(environmentId, request.getProcessDefinitionId(),
                                                request.getFrom(), request.getTo());
                        case "jobs" -> jobRepository.countForExport(environmentId, request.getProcessDefinitionId(),
                                        request.getFrom(), request.getTo());
                        default ->
                                throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Unknown export scope: " + request.getScope());
                };
        }

        private List<Map<String, Object>> fetchRowsForScope(UUID environmentId, ExportReportRequest request) {
                // Step 1: Retrieve matching records directly formatted for tabular data
                // serialization
                return switch (request.getScope()) {
                        case "instances" -> processInstanceRepository.fetchRowsForExport(environmentId,
                                        request.getProcessDefinitionId(), request.getFrom(), request.getTo());
                        case "incidents" ->
                                incidentRepository.fetchRowsForExport(environmentId, request.getProcessDefinitionId(),
                                                request.getFrom(), request.getTo());
                        case "jobs" -> jobRepository.fetchRowsForExport(environmentId, request.getProcessDefinitionId(),
                                        request.getFrom(), request.getTo());
                        default ->
                                throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Unknown export scope: " + request.getScope());
                };
        }
}