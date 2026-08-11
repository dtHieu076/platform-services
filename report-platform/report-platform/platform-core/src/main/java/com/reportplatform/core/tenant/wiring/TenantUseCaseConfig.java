package com.reportplatform.core.tenant.wiring;

import com.reportplatform.core.tenant.application.port.in.ArchiveTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.CreateTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.SearchTenantsUseCase;
import com.reportplatform.core.tenant.application.port.in.UpdateTenantStatusUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;
import com.reportplatform.core.tenant.application.port.out.TenantReadModel;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.application.usecase.ArchiveTenantUseCaseImpl;
import com.reportplatform.core.tenant.application.usecase.CreateTenantUseCaseImpl;
import com.reportplatform.core.tenant.application.usecase.GetTenantUseCaseImpl;
import com.reportplatform.core.tenant.application.usecase.SearchTenantsUseCaseImpl;
import com.reportplatform.core.tenant.application.usecase.UpdateTenantStatusUseCaseImpl;
import com.reportplatform.core.tenant.infrastructure.transaction.TransactionalArchiveTenantUseCase;
import com.reportplatform.core.tenant.infrastructure.transaction.TransactionalCreateTenantUseCase;
import com.reportplatform.core.tenant.infrastructure.transaction.TransactionalUpdateTenantStatusUseCase;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * §10.2 — Bean UseCase: bọc TransactionalXxxUseCase decorator TRƯỚC KHI expose.
 * Read use case → KHÔNG cần transaction decorator.
 */
@Configuration
class TenantUseCaseConfig {

    @Bean
    CreateTenantUseCase createTenantUseCase(TenantRepository repository,
                                            TenantEventPublisher publisher) {
        CreateTenantUseCase core = new CreateTenantUseCaseImpl(repository, publisher);
        return new TransactionalCreateTenantUseCase(core);
    }

    @Bean
    UpdateTenantStatusUseCase updateTenantStatusUseCase(TenantRepository repository,
                                                       TenantEventPublisher publisher) {
        UpdateTenantStatusUseCase core = new UpdateTenantStatusUseCaseImpl(repository, publisher);
        return new TransactionalUpdateTenantStatusUseCase(core);
    }

    @Bean
    ArchiveTenantUseCase archiveTenantUseCase(TenantRepository repository,
            TenantEventPublisher publisher,
            List<TenantDependencyContributor> contributors) {
        ArchiveTenantUseCase core = new ArchiveTenantUseCaseImpl(repository, publisher, contributors);
        return new TransactionalArchiveTenantUseCase(core);
    }

    @Bean
    GetTenantUseCase getTenantUseCase(TenantReadModel readModel) {
        return new GetTenantUseCaseImpl(readModel);
    }

    @Bean
    SearchTenantsUseCase searchTenantsUseCase(TenantReadModel readModel) {
        return new SearchTenantsUseCaseImpl(readModel);
    }
}