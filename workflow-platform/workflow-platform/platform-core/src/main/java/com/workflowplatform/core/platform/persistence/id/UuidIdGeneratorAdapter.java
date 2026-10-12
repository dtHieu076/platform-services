package com.workflowplatform.core.platform.persistence.id;

import com.workflowplatform.core.shared.port.IdGeneratorPort;
import java.util.UUID;

/** Default UUID identifier generator. */
public final class UuidIdGeneratorAdapter implements IdGeneratorPort {
    @Override
    public UUID newId() {
        return UUID.randomUUID();
    }
}
