package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.command.CreateNotificationChannelCommand;
import com.workflowplatform.core.notification.application.mapper.NotificationChannelViewMapper;
import com.workflowplatform.core.notification.application.port.in.CreateNotificationChannelUseCase;
import com.workflowplatform.core.notification.application.port.out.*;
import com.workflowplatform.core.notification.application.view.NotificationChannelView;
import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import com.workflowplatform.core.notification.domain.policy.NotificationChannelPolicy;
import com.workflowplatform.core.notification.domain.valueobject.*;
import java.util.UUID;

public final class CreateNotificationChannelHandler implements CreateNotificationChannelUseCase {
    private final NotificationChannelRepositoryPort repository; private final NotificationEnvironmentPort environments; private final NotificationSecurityPort security; private final NotificationTimePort time; private final NotificationChannelPolicy policy; private final NotificationChannelViewMapper mapper;
    public CreateNotificationChannelHandler(NotificationChannelRepositoryPort repository, NotificationEnvironmentPort environments, NotificationSecurityPort security, NotificationTimePort time, NotificationChannelPolicy policy, NotificationChannelViewMapper mapper) { this.repository=repository; this.environments=environments; this.security=security; this.time=time; this.policy=policy; this.mapper=mapper; }
    public NotificationChannelView execute(CreateNotificationChannelCommand command) { var channel = new NotificationChannel(NotificationChannelId.of(UUID.randomUUID()), environments.resolve(command.environment()), command.name(), NotificationChannelType.of(command.type()), NotificationChannelConfig.of(command.config()), security.currentActorId(), time.now(), time.now()); policy.validate(channel); return mapper.toView(repository.save(channel)); }
}
