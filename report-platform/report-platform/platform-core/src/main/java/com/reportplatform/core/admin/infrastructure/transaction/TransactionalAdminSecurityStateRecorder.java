package com.reportplatform.core.admin.infrastructure.transaction;

import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.AdminSecurityStateRecorder;
import com.reportplatform.core.admin.domain.model.Admin;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * REQUIRES_NEW — luôn commit độc lập với luồng gọi (G3). Nhờ vậy, khi đăng nhập sai
 * và use case ném exception, việc tăng failedAttempts / đặt lockedUntil VẪN được lưu,
 * và audit (RecordAuditUseCase REQUIRED) join tx MỚI này → cùng commit.
 *
 * <p>save() dùng mapper tạo entity mới (stateless) nên an toàn trong tx tách biệt.
 */
public class TransactionalAdminSecurityStateRecorder implements AdminSecurityStateRecorder {

    private final AdminRepository repository;
    private final AdminEventPublisher publisher;

    public TransactionalAdminSecurityStateRecorder(AdminRepository repository,
                                                   AdminEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Admin admin) {
        Admin saved = repository.save(admin);
        publisher.publishAll(saved.pullDomainEvents());
    }
}