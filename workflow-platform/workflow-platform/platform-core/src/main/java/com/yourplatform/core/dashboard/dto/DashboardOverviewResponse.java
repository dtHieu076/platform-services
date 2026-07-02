package com.yourplatform.core.dashboard.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponse {
    private Integer runningInstanceCount;
    private Integer openIncidentCount;
    private BigDecimal jobThroughputPerMinute;
    private List<TopFailingProcess> topFailingProcesses;
    private Integer serviceOnlineCount;
    private Integer serviceOfflineCount;
    private Integer syncConsumerLagSeconds;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFailingProcess {
        private UUID processDefinitionId;
        private String processName;
        private Integer openIncidentCount;
    }
}
