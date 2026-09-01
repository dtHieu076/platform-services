package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Outbound Port: Quản lý lịch sử các phiên bản Process Definition Version.
 */
public interface ProcessDefinitionVersionRepositoryPort {

    /**
     * Tìm một phiên bản cụ thể theo ID quy trình và số phiên bản.
     */
    Optional<ProcessDefinitionVersion> findByDefinitionIdAndVersion(UUID processDefinitionId, int versionNumber);

    /**
     * Lấy toàn bộ danh sách lịch sử phiên bản của một quy trình (sắp xếp giảm dần).
     */
    List<ProcessDefinitionVersion> findByDefinitionId(UUID processDefinitionId);

    /**
     * Lưu bản ghi phiên bản mới vào CSDL.
     */
    ProcessDefinitionVersion save(ProcessDefinitionVersion version);
}