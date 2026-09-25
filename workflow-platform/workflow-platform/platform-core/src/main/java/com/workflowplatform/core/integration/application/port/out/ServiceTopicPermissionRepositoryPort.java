package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ServiceTopicPermissionRepositoryPort {

    /**
     * Thay thế toàn bộ quyền Topic hiện tại của Service.
     *
     * Operation này phục vụ màn hình quản trị permission
     * thủ công, không được dùng trong luồng deploy.
     */
    void replace(
            UUID serviceId,
            Set<String> topicNames,
            UUID actorId
    );

    /**
     * Cấp thêm một quyền Topic cho Service.
     *
     * Operation có tính idempotent:
     * nếu permission active đã tồn tại thì không tạo thêm.
     *
     * Operation không revoke hoặc xóa permission khác.
     */
    void grant(
            UUID serviceId,
            UUID topicId,
            String topicName,
            UUID actorId
    );

    List<ServiceTopicPermissionView> list(
            UUID serviceId
    );
}