package com.workflowplatform.core.platform.persistence.id;

import java.util.UUID;

import com.workflowplatform.core.shared.application.port.out.IdGeneratorPort;

/** Default UUID identifier generator. */
public final class UuidIdGeneratorAdapter implements IdGeneratorPort {
    @Override
    public UUID newId() {
        return UUID.randomUUID();
    }
}
