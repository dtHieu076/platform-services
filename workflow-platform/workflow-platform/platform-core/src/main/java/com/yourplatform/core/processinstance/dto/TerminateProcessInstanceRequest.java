package com.yourplatform.core.processinstance.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TerminateProcessInstanceRequest {
    private String reason;
    private Boolean notifyActiveWorkers;
}
