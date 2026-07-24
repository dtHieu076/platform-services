package com.workflowplatform.core.user.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SsoTestConnectionResponse {
    private Boolean success;
    private String message;
}
