package com.reportplatform.core.sharepermission.wiring;

import com.reportplatform.core.sharepermission.application.port.in.*;
import com.reportplatform.core.sharepermission.application.port.out.*;
import com.reportplatform.core.sharepermission.application.usecase.*;
import com.reportplatform.core.sharepermission.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SharePermissionUseCaseConfig {

    @Bean
    GrantSharePermissionUseCase grantSharePermissionUseCase(
            SharePermissionRepository r, DefinitionOwnershipPort o, SharePermissionEventPublisher p) {
        return new TransactionalGrantSharePermissionUseCase(
                new GrantSharePermissionUseCaseImpl(r, o, p));
    }

    @Bean
    UpdateSharePermissionUseCase updateSharePermissionUseCase(
            SharePermissionRepository r, SharePermissionEventPublisher p) {
        return new TransactionalUpdateSharePermissionUseCase(
                new UpdateSharePermissionUseCaseImpl(r, p));
    }

    @Bean
    RevokeSharePermissionUseCase revokeSharePermissionUseCase(
            SharePermissionRepository r, SharePermissionEventPublisher p) {
        return new TransactionalRevokeSharePermissionUseCase(
                new RevokeSharePermissionUseCaseImpl(r, p));
    }

    @Bean
    GetSharePermissionUseCase getSharePermissionUseCase(SharePermissionReadModel rm) {
        return new GetSharePermissionUseCaseImpl(rm);
    }

    @Bean
    ListSharePermissionsUseCase listSharePermissionsUseCase(SharePermissionReadModel rm) {
        return new ListSharePermissionsUseCaseImpl(rm);
    }

    @Bean
    CheckPermissionUseCase checkPermissionUseCase(SharePermissionReadModel rm) {
        return new CheckPermissionUseCaseImpl(rm);
    }
}
