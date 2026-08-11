package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.command.ArchiveTenantCommand;
import com.reportplatform.core.tenant.application.port.in.ArchiveTenantUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;
import com.reportplatform.core.tenant.application.port.out.TenantDependencySnapshot;
import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.domain.exception.TenantHasActiveDependenciesException;
import com.reportplatform.core.tenant.domain.exception.TenantNotFoundException;
import com.reportplatform.core.tenant.domain.model.Tenant;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * POJO thuần. §6 R4: KHÔNG @Service/@Transactional. Wrap bởi
 * TransactionalArchiveTenantUseCase.
 *
 * <p>S4 [BD-1]: force=false → gom describe() từ mọi contributor; nếu còn ACTIVE → chặn.
 * <p>S5 [BD-1]: force=true  → cascade deactivateActiveFor() rồi archive.
 */
public final class ArchiveTenantUseCaseImpl implements ArchiveTenantUseCase {

    private final TenantRepository repository;
    private final TenantEventPublisher publisher;
    private final List<TenantDependencyContributor> contributors;

    public ArchiveTenantUseCaseImpl(TenantRepository repository,
                                    TenantEventPublisher publisher,
                                    List<TenantDependencyContributor> contributors) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.contributors = Objects.requireNonNull(contributors, "contributors");
    }

    @Override
    public TenantDetailView execute(ArchiveTenantCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId id = TenantId.of(cmd.tenantId());

        Tenant tenant = repository.findById(id)
                .orElseThrow(() -> new TenantNotFoundException(id));

        if (!cmd.force()) {
            // [S4] CHẶN nếu còn bất kỳ phụ thuộc ACTIVE
            List<TenantDependencySnapshot> active = contributors.stream()
                    .map(c -> c.describe(id))
                    .filter(TenantDependencySnapshot::hasActive)
                    .toList();
            if (!active.isEmpty()) {
                String detail = active.stream()
                        .map(s -> s.dependencyType() + "=" + s.activeCount())
                        .collect(Collectors.joining(", "));
                throw new TenantHasActiveDependenciesException(id, detail);
            }
        } else {
            // [S5] cascade deactivate các registration deactivate-được
            contributors.forEach(c -> c.deactivateActiveFor(id));
        }

        // Domain guard transition (S6 nếu đã ARCHIVED → InvalidTenantStatusTransitionException)
        tenant.archive(cmd.reason());
        Tenant saved = repository.save(tenant);

        // audit TENANT_ARCHIVED qua TenantStatusChangedEvent (đã là AuditableEvent — giai đoạn 1)
        publisher.publishAll(saved.pullDomainEvents());
        return TenantViewFactory.detailOf(saved);
    }
}