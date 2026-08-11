package com.reportplatform.core.tenant.application.port.out;

import com.reportplatform.core.shared.domain.vo.TenantId;

/**
 * Port out (B3) — mỗi bounded context phụ thuộc tenant cung cấp 1 implementation
 * để tenant KIỂM TRA và CASCADE deactivate mà KHÔNG truy vấn trực tiếp
 * bảng của context đó.
 *
 * <p>Open/Closed: thêm context mới = thêm 1 bean contributor, KHÔNG sửa tenant.
 */
public interface TenantDependencyContributor {

    /** mô tả số phụ thuộc ACTIVE hiện tại (activeCount = 0 nếu không còn). */
    TenantDependencySnapshot describe(TenantId tenantId);

    /**
     * (force-archive): vô hiệu hoá các phụ thuộc CÓ THỂ deactivate (registration).
     * Trả về số bản ghi đã deactivate. Mặc định 0 cho loại không deactivate được
     * (report definition, job) — chúng chỉ tham gia chặn ở S4.
     */
    default int deactivateActiveFor(TenantId tenantId) {
        return 0;
    }
}