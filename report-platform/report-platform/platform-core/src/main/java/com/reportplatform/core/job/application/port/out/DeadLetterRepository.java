package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.DeadLetterRecord;

import java.util.Optional;
import java.util.UUID;

public interface DeadLetterRepository {
    Optional<DeadLetterRecord> findById(UUID id);
    DeadLetterRecord save(DeadLetterRecord record);
}
