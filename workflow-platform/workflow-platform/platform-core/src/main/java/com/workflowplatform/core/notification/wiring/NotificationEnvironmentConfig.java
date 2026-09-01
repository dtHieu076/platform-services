package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import com.workflowplatform.core.notification.infrastructure.environment.NotificationEnvironmentAdapter;
import org.springframework.context.annotation.*;
@Configuration public class NotificationEnvironmentConfig { @Bean NotificationEnvironmentPort notificationEnvironmentPort(){return new NotificationEnvironmentAdapter();} }
