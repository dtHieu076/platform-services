package com.reportplatform.core.sharepermission.wiring;

import com.reportplatform.core.sharepermission.application.port.in.*;
import com.reportplatform.core.sharepermission.application.port.out.*;
import com.reportplatform.core.sharepermission.application.usecase.*;
import com.reportplatform.core.sharepermission.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class SharePermissionUseCaseConfig {

    /** US-14: grant bean thêm TenantStatusLookupPort (S3) + Clock (BD-4). */
    @Bean
    GrantSharePermissionUseCase grantSharePermissionUseCase(
            SharePermissionRepository r, DefinitionOwnershipPort o, SharePermissionEventPublisher p,
            TenantStatusLookupPort tenantStatusLookup, Clock systemClock) {
        return new TransactionalGrantSharePermissionUseCase(
                new GrantSharePermissionUseCaseImpl(r, o, p, tenantStatusLookup, systemClock));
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
