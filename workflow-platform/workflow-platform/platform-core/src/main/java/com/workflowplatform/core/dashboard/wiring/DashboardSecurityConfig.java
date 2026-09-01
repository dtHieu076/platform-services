package com.workflowplatform.core.dashboard.wiring;

import com.workflowplatform.core.dashboard.application.port.out.CurrentReportActorPort;
import com.workflowplatform.core.dashboard.infrastructure.security.CurrentReportActorAdapter;
import com.workflowplatform.core.shared.application.security.ActorContextPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardSecurityConfig {

    /**
     * Khởi tạo Adapter truy xuất thông tin Actor hiện tại phục vụ cho các chức năng thống kê và báo cáo.
     */
    @Bean
    CurrentReportActorPort currentReportActorPort(
            ActorContextPort actorContext
    ) {
        return new CurrentReportActorAdapter(actorContext);
    }
}