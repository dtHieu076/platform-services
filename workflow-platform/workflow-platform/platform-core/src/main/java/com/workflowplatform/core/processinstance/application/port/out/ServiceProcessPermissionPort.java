package com.workflowplatform.core.processinstance.application.port.out;

import java.util.UUID;

/**
 * Outbound port kiểm tra Service actor có được cấp quyền start một process definition hay không.
 *
 * <p>Đây là cơ chế phân quyền song song với team scope của User actor:
 *
 * <ul>
 *   <li>User actor → {@code user_team_scopes} (qua {@code ActorPrincipal.teamScopeIds()})
 *   <li>Service actor → {@code service_process_permissions} (qua port này)
 * </ul>
 *
 * <p>Port thuộc processinstance module; adapter ở tầng infrastructure sẽ kết nối sang bảng của
 * integration module để tránh phụ thuộc chéo ở tầng application.
 */
public interface ServiceProcessPermissionPort {

  boolean isGranted(UUID serviceId, UUID processDefinitionId);
}
