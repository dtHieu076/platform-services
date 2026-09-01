package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.port.out.NotificationAuditPort;
import com.workflowplatform.core.notification.infrastructure.audit.NotificationAuditAdapter;
import org.springframework.context.annotation.*;
@Configuration public class NotificationAuditConfig { @Bean NotificationAuditPort notificationAuditPort(){return new NotificationAuditAdapter();} }
