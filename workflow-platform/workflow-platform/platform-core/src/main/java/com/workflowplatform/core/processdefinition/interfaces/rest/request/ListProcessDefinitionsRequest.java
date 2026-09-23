package com.workflowplatform.core.processdefinition.interfaces.rest.request;

import java.util.List;
import java.util.UUID;

/**
 * REST query contract cho chức năng xem danh sách quy trình.
 *
 * Các giá trị mặc định, kiểm tra whitelist và chuẩn hóa dữ liệu
 * sẽ được thực hiện tại REST mapper trong lượt triển khai Backend.
 */
public record ListProcessDefinitionsRequest(
        Integer page,
        Integer pageSize,
        String search,
        String status,
        UUID ownerTeamId,
        List<String> tags,
        String sortBy,
        String sortDir
) {
}