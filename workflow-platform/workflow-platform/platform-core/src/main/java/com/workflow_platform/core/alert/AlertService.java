package com.workflow_platform.core.alert;

import com.workflow_platform.core.alert.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import java.util.List;
import java.util.UUID;

public interface AlertService {
    DashboardOverviewResponse getDashboardOverview();
    List<ProcessPerformanceResponse> getProcessPerformance(UUID processDefinitionId, String from, String to, String granularity);
    List<ServicePerformanceResponse> getServicePerformance(List<UUID> serviceIds, String from, String to);
    AlertRuleResponse createAlertRule(CreateAlertRuleRequest request);
    List<AlertRuleResponse> listAlertRules();
    AlertRuleResponse updateAlertRule(UUID id, UpdateAlertRuleRequest request);
    void deleteAlertRule(UUID id);
    NotificationChannelResponse createNotificationChannel(CreateNotificationChannelRequest request);
    List<NotificationChannelResponse> listNotificationChannels();
    Object testNotificationChannel(UUID id);
    BackgroundJobResponse exportReport(ExportReportRequest request);
}