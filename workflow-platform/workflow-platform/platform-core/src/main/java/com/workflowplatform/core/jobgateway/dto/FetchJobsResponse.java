package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FetchJobsResponse {
    private List<ActivatedJobDto> jobs;
    private Integer fetchedCount;
}
