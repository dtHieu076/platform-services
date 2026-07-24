package com.reportplatform.core.auditlog.infrastructure.transaction;

import com.reportplatform.core.auditlog.application.command.RecordAuditCommand;
import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRecordAuditUseCase implements RecordAuditUseCase {

    private final RecordAuditUseCase delegate;

    public TransactionalRecordAuditUseCase(RecordAuditUseCase d) {
        this.delegate = Objects.requireNonNull(d);
    }

    /**
     * REQUIRED — nếu caller đã có tx thì join; nếu không thì tạo mới.
     * Cho phép audit rollback cùng caller khi hành động thất bại.
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void execute(RecordAuditCommand command) {
        delegate.execute(command);
    }
}
