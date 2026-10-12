package com.workflowplatform.core.processdefinition.service;

import java.util.UUID;

/**
 * Phục hồi process definition bị mất trên workflow engine (ví dụ Zeebe mất state do volume bị xóa)
 * bằng cách deploy lại version mới nhất từ DB.
 */
public interface ProcessDefinitionRecoveryService {

  /**
   * Deploy lại version mới nhất của process definition lên Zeebe và cập nhật lại
   * zeebe_deployment_key / zeebe_process_definition_key trong DB.
   *
   * <p>Idempotent theo nghĩa: nếu Zeebe đã có (không xảy ra trường hợp này trong luồng lazy
   * recovery), Zeebe vẫn tạo version mới — chấp nhận được vì mục tiêu là khôi phục khả năng
   * execute.
   *
   * @return true nếu deploy lại thành công, false nếu không tìm thấy version trong DB.
   */
  boolean redeployLatest(UUID processDefinitionId, int versionNumber);
}
