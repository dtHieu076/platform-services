package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserInvitationPort; import com.workflowplatform.core.identityaccess.user.infrastructure.notification.UserInvitationAdapter; import org.springframework.context.annotation.*;

@Configuration public class UserNotificationConfig { @Bean UserInvitationPort userInvitationPort(){return new UserInvitationAdapter();} }
