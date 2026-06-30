package com.workflow_platform.core.alert.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponse {
    private long runningInstanceCount;
    private long openIncidentCount;
    private BigDecimal taskThroughputPerMinute;
    private List<TopFailingProcess> topFailingProcesses;
    private long serviceOnlineCount;
    private long serviceOfflineCount;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFailingProcess {
        private String processDefinitionId;
        private String processName;
        private long openIncidentCount;
    }
}