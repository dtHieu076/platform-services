package com.yourplatform.core.incident.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetryIncidentRequest {
    private String note;
}
