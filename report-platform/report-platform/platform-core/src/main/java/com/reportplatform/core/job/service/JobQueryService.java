package com.reportplatform.core.job.service;

import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.ReportJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobQueryService {

    private final ReportJobRepository reportJobRepository;

    @Transactional(readOnly = true)
    public PageResponse<JobSummaryResponse> listJobs(UUID tenantId, String reportCode,
            String status, Instant from, Instant to,
            int page, int pageSize) {

        // Step 1: Parse filtering status
        ReportJobEntity.JobStatus parsedStatus = parseStatus(status);

        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        // Step 2: Query filtered jobs page
        Page<ReportJobEntity> result = reportJobRepository.findWithFilters(
                tenantId, reportCode, parsedStatus, from, to, pageable);

        // Step 3: Return paged summary
        Page<JobSummaryResponse> mapped = result.map(this::toSummary);

        return PageResponse.<JobSummaryResponse>builder()
                .items(mapped.getContent())
                .page(mapped.getNumber())
                .pageSize(mapped.getSize())
                .totalItems(mapped.getTotalElements())
                .build();
    }

    private ReportJobEntity.JobStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }
        try {
            return ReportJobEntity.JobStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    "JOB_014",
                    "Invalid job status value: " + status,
                    HttpStatus.BAD_REQUEST);
        }
    }

    private JobSummaryResponse toSummary(ReportJobEntity job) {
        return JobSummaryResponse.builder()
                .reportRequestId(job.getId())
                .tenantId(job.getTenant() != null ? job.getTenant().getId() : null)
                .reportCode(job.getReportDefinitionVersion() != null
                        && job.getReportDefinitionVersion().getReportDefinition() != null
                                ? job.getReportDefinitionVersion().getReportDefinition().getReportCode()
                                : null)
                .status(job.getStatus())
                .createdAt(job.getCreatedAt())
                .completedAt(job.getCompletedAt())
                .build();
    }
}