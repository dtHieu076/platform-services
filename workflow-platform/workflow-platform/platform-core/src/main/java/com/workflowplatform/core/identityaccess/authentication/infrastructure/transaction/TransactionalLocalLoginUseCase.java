package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationSessionView;
import com.workflowplatform.core.shared.application.error.BusinessException;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional Decorator cho Use Case đăng nhập nội bộ.
 */
public class TransactionalLocalLoginUseCase implements LocalLoginUseCase {

    private final LocalLoginUseCase delegate;

    public TransactionalLocalLoginUseCase(LocalLoginUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Không rollback khi gặp BusinessException để đảm bảo đếm lỗi failure counter
     * và Audit Log vẫn được lưu vào DB trước khi trả lỗi 401/429.
     */
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthenticationSessionView execute(LocalLoginCommand command) {
        // Ủy quyền xử lý logic đăng nhập chính cho delegate
        return delegate.execute(command);
    }
}