package com.reportplatform.core.auditlog.application.port.out;

public interface CurrentActorProvider {
    AuditActor currentActor();
}