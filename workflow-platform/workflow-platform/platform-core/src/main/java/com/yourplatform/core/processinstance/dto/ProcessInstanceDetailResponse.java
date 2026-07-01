package com.yourplatform.core.processinstance.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceDetailResponse {
    private UUID id;
    private Long zeebeProcessInstanceKey;
    private UUID processDefinitionId;
    private String processKey;
    private String processName;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private String startedByName;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private String terminateReason;
    private List<ActiveElement> activeElements;
    private List<VariableItem> variables;
    private List<ActiveJobItem> activeJobs;
    private List<OpenIncidentItem> openIncidents;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActiveElement {
        private Long elementInstanceKey;
        private String elementId;
        private String elementName;
        private String elementType;
        private OffsetDateTime enteredAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariableItem {
        private String variableName;
        private Object currentValue;
        private Long scopeElementInstanceKey;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActiveJobItem {
        private UUID jobId;
        private Long zeebeJobKey;
        private String topicName;
        private String elementId;
        private String elementName;
        private String status;
        private String lockedByService;
        private OffsetDateTime lockExpiryTime;
        private Integer retryRemaining;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OpenIncidentItem {
        private UUID incidentId;
        private String incidentType;
        private String incidentMessage;
        private OffsetDateTime createdAt;
    }
}
