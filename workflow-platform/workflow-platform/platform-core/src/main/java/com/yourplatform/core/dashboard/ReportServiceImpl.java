package com.yourplatform.core.dashboard;

import com.yourplatform.core.backgroundjob.BackgroundJobEntity;
import com.yourplatform.core.backgroundjob.BackgroundJobRepository;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.dashboard.dto.ExportReportRequest;
import com.yourplatform.core.dashboard.dto.ProcessPerformanceResponse;
import com.yourplatform.core.dashboard.dto.ServicePerformanceResponse;
import com.yourplatform.core.incident.IncidentRepository;
import com.yourplatform.core.infrastructure.report.ReportFileGenerator;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.job.JobRepository;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Implements UC-54 (process performance), UC-55 (service performance) and UC-58 (export). */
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
    private final ObjectMapper objectMapper;

    @Override
    public List<ProcessPerformanceResponse> getProcessPerformance(String environment, UUID processDefinitionId,
                                                                    OffsetDateTime from, OffsetDateTime to) {
        // Step 1: resolve environment and default time range (last 30 days)
        UUID environmentId = environmentResolver.resolve(environment);
        OffsetDateTime effectiveFrom = from == null ? OffsetDateTime.now().minusDays(30) : from;
        OffsetDateTime effectiveTo = to == null ? OffsetDateTime.now() : to;

        // Step 2: delegate the aggregation query to the repository (grouped by day)
        return processInstanceRepository.computeProcessPerformance(environmentId, processDefinitionId, effectiveFrom, effectiveTo);
    }

    @Override
    public List<ServicePerformanceResponse> getServicePerformance(String environment, OffsetDateTime from, OffsetDateTime to) {
        // Step 1: resolve environment and default time range (last 7 days)
        UUID environmentId = environmentResolver.resolve(environment);
        OffsetDateTime effectiveFrom = from == null ? OffsetDateTime.now().minusDays(7) : from;
        OffsetDateTime effectiveTo = to == null ? OffsetDateTime.now() : to;

        // Step 2: aggregate throughput/error-rate/latency grouped by service
        return jobRepository.computeServicePerformance(environmentId, effectiveFrom, effectiveTo);
    }

    @Override
    @Transactional
    public Map<String, Object> export(String environment, ExportReportRequest request) {
        // Step 1: resolve environment and count rows in scope
        UUID environmentId = environmentResolver.resolve(environment);
        long estimatedRows = countRowsForScope(environmentId, request);
        var currentUser = authContextService.requireCurrentUser();

        if (estimatedRows > EXPORT_ASYNC_THRESHOLD) {
            // Step 2a: large dataset — enqueue a background job, ReportExportWorker emails the download link
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("report_export");
            job.setStatus("queued");
            job.setPayload(writeJson(Map.of("environmentId", environmentId, "scope", request.getScope(),
                    "processDefinitionId", request.getProcessDefinitionId(), "from", request.getFrom(), "to", request.getTo())));
            job.setCreatedBy(currentUser.getId());
            job.setCreatedAt(OffsetDateTime.now());
            backgroundJobRepository.save(job);
            return Map.of("jobId", job.getId(), "status", "queued", "estimatedRows", estimatedRows);
        }

        // Step 2b: small dataset — generate the file synchronously
        List<Map<String, Object>> rows = fetchRowsForScope(environmentId, request);
        String filePath = reportFileGenerator.generateCsv(request.getScope(), rows);
        return Map.of("status", "completed", "filePath", filePath, "rowCount", rows.size());
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private long countRowsForScope(UUID environmentId, ExportReportRequest request) {
        return switch (request.getScope()) {
            case "instances" -> processInstanceRepository.countForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            case "incidents" -> incidentRepository.countForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            case "jobs" -> jobRepository.countForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            default -> throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown export scope: " + request.getScope());
        };
    }

    private List<Map<String, Object>> fetchRowsForScope(UUID environmentId, ExportReportRequest request) {
        return switch (request.getScope()) {
            case "instances" -> processInstanceRepository.fetchRowsForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            case "incidents" -> incidentRepository.fetchRowsForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            case "jobs" -> jobRepository.fetchRowsForExport(environmentId, request.getProcessDefinitionId(), request.getFrom(), request.getTo());
            default -> throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown export scope: " + request.getScope());
        };
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to serialize export job payload");
        }
    }
}
