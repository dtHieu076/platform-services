package com.reportplatform.core.job.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscardDeadLetterRequest {
    @NotBlank(message = "discardReason is required")
    private String discardReason;
}
