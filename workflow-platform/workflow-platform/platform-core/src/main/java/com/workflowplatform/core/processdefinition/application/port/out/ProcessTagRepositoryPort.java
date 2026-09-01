package com.workflowplatform.core.processdefinition.application.port.out;

import java.util.List;
import java.util.UUID;

/**
 * Outbound Port: Lưu trữ và đồng bộ quan hệ thẻ phân loại (Tags) và Topics được
 * tham chiếu.
 */
public interface ProcessTagRepositoryPort {

    /**
     * Lấy danh sách tên tags/topics gắn với định nghĩa quy trình.
     */
    List<String> findTagNames(UUID processDefinitionId);

    /**
     * Đồng bộ thay thế toàn bộ danh sách tags/topics cho quy trình.
     */
    void replaceTags(UUID processDefinitionId, List<String> tagNames);
}