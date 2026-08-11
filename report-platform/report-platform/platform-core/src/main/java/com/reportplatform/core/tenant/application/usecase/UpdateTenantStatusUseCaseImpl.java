package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.command.UpdateTenantStatusCommand;
import com.reportplatform.core.tenant.application.port.in.UpdateTenantStatusUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.domain.exception.TenantNotFoundException;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantStatus;

import java.util.Objects;

public final class UpdateTenantStatusUseCaseImpl implements UpdateTenantStatusUseCase {

    private final TenantRepository repository;
    private final TenantEventPublisher publisher;

    public UpdateTenantStatusUseCaseImpl(TenantRepository repository, TenantEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    @Override
    public TenantDetailView execute(UpdateTenantStatusCommand cmd) {
        Objects.requireNonNull(cmd, "command");

        // ARCHIVED PHẢI đi qua ArchiveTenantUseCase
        // Endpoint này chỉ phục vụ ACTIVE <-> SUSPENDED
        if (cmd.newStatus() == TenantStatus.ARCHIVED) {
            throw new IllegalArgumentException(
                    "Lưu trữ tenant phải dùng endpoint archive/force-archive (có kiểm tra phụ thuộc).");
        }

        TenantId id = TenantId.of(cmd.tenantId());
        Tenant tenant = repository.findById(id)
                .orElseThrow(() -> new TenantNotFoundException(id));

        tenant.changeStatus(cmd.newStatus(), cmd.reason());
        Tenant saved = repository.save(tenant);

        publisher.publishAll(saved.pullDomainEvents());
        return TenantViewFactory.detailOf(saved);
    }
}