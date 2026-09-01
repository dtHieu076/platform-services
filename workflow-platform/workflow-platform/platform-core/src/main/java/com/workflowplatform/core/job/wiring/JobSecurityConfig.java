package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.application.port.out.CurrentJobViewerPort;
import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.domain.policy.JobReadScopePolicy;
import com.workflowplatform.core.job.infrastructure.security.CurrentJobViewerAdapter;
import com.workflowplatform.core.job.infrastructure.security.JobScopeAuthorizationAdapter;
import com.workflowplatform.core.shared.application.security.ActorContextPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobSecurityConfig {

    /**
     * Khởi tạo Adapter truy xuất thông tin người xem công việc (Job Viewer) hiện tại từ ngữ cảnh bảo mật.
     */
    @Bean
    CurrentJobViewerPort currentJobViewerPort(
            ActorContextPort actorContext
    ) {
        return new CurrentJobViewerAdapter(actorContext);
    }

    /**
     * Khởi tạo Adapter xử lý ủy quyền và kiểm tra phạm vi truy cập (Scope Authorization) của công việc.
     */
    @Bean
    JobScopeAuthorizationPort jobScopeAuthorizationPort(
            JobReadScopePolicy policy
    ) {
        return new JobScopeAuthorizationAdapter(policy);
    }
}