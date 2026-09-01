package com.workflowplatform.core.notification.wiring;

import com.workflowplatform.core.notification.application.port.out.*;
import com.workflowplatform.core.notification.infrastructure.security.*;
import org.springframework.context.annotation.*;
@Configuration public class NotificationSecurityConfig {
 @Bean NotificationSecurityPort notificationSecurityPort(){return new NotificationSecurityAdapter();}
 @Bean NotificationEncryptionPort notificationEncryptionPort(){return new NotificationEncryptionAdapter();}
 @Bean NotificationSigningPort notificationSigningPort(){return new NotificationSigningAdapter();}
 @Bean NotificationTokenGeneratorPort notificationTokenGeneratorPort(){return new NotificationTokenGeneratorAdapter();}
}
