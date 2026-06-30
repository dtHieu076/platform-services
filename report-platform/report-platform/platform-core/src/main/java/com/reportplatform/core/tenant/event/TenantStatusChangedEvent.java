package com.reportplatform.core.tenant.event;

import com.reportplatform.core.tenant.TenantEntity.TenantStatus;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

@Getter
public class TenantStatusChangedEvent extends ApplicationEvent {
    private final UUID tenantId;
    private final TenantStatus oldStatus;
    private final TenantStatus newStatus;
    private final String reason;

    public TenantStatusChangedEvent(Object source, UUID tenantId, TenantStatus oldStatus, TenantStatus newStatus,
            String reason) {
        super(source);
        this.tenantId = tenantId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.reason = reason;
    }
}