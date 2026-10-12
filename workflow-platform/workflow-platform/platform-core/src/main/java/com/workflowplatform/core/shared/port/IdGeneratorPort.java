package com.workflowplatform.core.shared.port;

import java.util.UUID;

/** Technology-neutral source of new identifiers. */
@FunctionalInterface
public interface IdGeneratorPort {
  UUID newId();
}
