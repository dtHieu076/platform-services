package com.reportplatform.core.tenant;

import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    // private final ReportDefinitionRepository reportDefinitionRepository;
    // private final ReportJobRepository reportJobRepository;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - request.tenantCode is not blank, max 64 chars (enforced by @NotBlank/@Size
     * on DTO)
     * - request.name is not blank, max 255 chars (enforced by DTO)
     * - Admin user has OPERATOR role or higher (enforced upstream via @RequireRole
     * + RoleCheckAspect)
     * - request.tenantCode must be unique across all tenants
     * 
     * STEPS:
     * 1. Check tenant code uniqueness via
     * tenantRepository.existsByTenantCode(request.tenantCode) -> if true, throw
     * TENANT_001
     * 2. Build new TenantEntity (tenantCode, name, description, status = ACTIVE)
     * 3. Persist entity via tenantRepository
     * 4. Record audit log entry "TENANT_CREATED" via AuditLogService (tenantId,
     * actor, details = {tenantCode, name})
     * 5. Map saved entity to TenantResponse and return
     * 
     * POST-CONDITIONS:
     * - A TenantEntity row exists with status = ACTIVE and the given tenantCode
     * - tenantCode uniqueness constraint is satisfied (also enforced at DB level
     * via unique = true)
     * - An audit log entry "TENANT_CREATED" exists referencing the new tenant
     * - Returned TenantResponse reflects persisted state (id, tenantCode, name,
     * description, status, createdAt, updatedAt)
     * 
     * EXCEPTIONS:
     * - TENANT_001: Tenant code already exists (409 CONFLICT)
     * 
     * SOLUTION (open business questions + proposed resolution):
     * - Q1: STEP 1 dùng existsByTenantCode để pre-check, nhưng đây là race
     * condition kinh điển (hai request tạo cùng tenantCode đồng thời đều pass
     * pre-check rồi cùng insert).
     * -> Đề xuất: vẫn giữ pre-check để trả lỗi 409 sớm và rõ ràng (UX tốt hơn),
     * nhưng bắt buộc bọc thêm catch DataIntegrityViolationException quanh save() ở
     * STEP 3, map về cùng TENANT_001 — vì unique constraint ở DB (tenant_code,
     * unique = true) là tuyến phòng thủ cuối cùng thật sự đảm bảo tính đúng đắn
     * dưới concurrency.
     * - Q2: tenantCode có cần normalize không (lowercase, trim, bỏ ký tự đặc biệt)
     * trước khi check unique/save? Nếu không normalize, "ACME" và "acme" được coi
     * là 2 tenant khác nhau dù có thể gây nhầm lẫn vận hành.
     * -> Đề xuất: chuẩn hoá tenantCode về lowercase + trim ở STEP 1 (trước khi
     * check tồn tại) để tránh duplicate "gần giống" — cần bạn xác nhận có đúng ý
     * định nghiệp vụ không, vì DTO hiện không có @Pattern ràng buộc ký tự cho phép.
     * - Q3: Actor ghi vào audit log (STEP 4) lấy từ đâu — chưa có tham số
     * AuthenticatedAdmin trong method signature.
     * -> Đề xuất: giống pattern đã nêu ở TemplateService, lấy từ SecurityContext
     * (AuthenticatedAdmin) qua một injected context holder, không truyền qua param
     * để giữ method signature khớp với Controller hiện tại.
     * - Q4: Nếu AuditLogService.record() thất bại (vd DB lỗi tạm thời) sau khi
     * tenant đã save thành công ở STEP 3, toàn bộ transaction có nên rollback
     * (tenant cũng bị huỷ tạo) hay audit log chỉ là "best-effort"?
     * -> Đề xuất: vì method có @Transactional bao trùm toàn bộ, mặc định audit log
     * lỗi sẽ rollback luôn cả tenant — cần xác nhận đây có phải hành vi mong muốn,
     * hay audit log nên tách transaction riêng (best-effort, không chặn nghiệp vụ
     * chính) để tránh một lỗi ghi log làm hỏng cả việc tạo tenant.
     */
    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - tenantId is not null
     * - request.status is not null (enforced by @NotNull on DTO)
     * - Admin user has SUPER_ADMIN role
     * - Tenant exists with given tenantId
     * 
     * STEPS:
     * 1. Find tenant by tenantId via tenantRepository.findById() -> if absent,
     * throw TENANT_002
     * 2. If request.status == DEACTIVATED, check for active resources belonging to
     * this tenant (active report definitions, in-flight report jobs not in a
     * terminal state) -> if any exist, throw TENANT_003
     * 3. Update tenant.status to request.status
     * 4. Persist updated entity via tenantRepository
     * 5. Record audit log entry "TENANT_STATUS_CHANGED" via AuditLogService
     * (tenantId, actor, details = {oldStatus, newStatus, reason = request.reason})
     * 6. Map updated entity to TenantResponse and return
     * 
     * POST-CONDITIONS:
     * - Tenant.status reflects request.status
     * - If new status is DEACTIVATED, no active resources existed for this tenant
     * at the time of the change
     * - An audit log entry "TENANT_STATUS_CHANGED" exists, including the provided
     * reason
     * - Returned TenantResponse reflects updated state (status, updatedAt)
     * 
     * EXCEPTIONS:
     * - TENANT_002: Tenant not found (404 NOT_FOUND)
     * - TENANT_003: Tenant has active resources, cannot deactivate (409 CONFLICT)
     * 
     * SOLUTION (open business questions + proposed resolution):
     * - Q1: STEP 1 dùng findById() (theo Javadoc), nhưng TenantRepository cũng có
     * sẵn findActiveById() — chưa rõ thao tác đổi status có cần require tenant đang
     * ACTIVE mới được tìm thấy, hay phải tìm được tenant ở bất kỳ status nào (kể cả
     * đã SUSPENDED) để có thể đổi tiếp.
     * -> Đề xuất: dùng findById() thuần (không filter status) vì nghiệp vụ này
     * chính là để chuyển đổi status, kể cả từ SUSPENDED -> ACTIVE (khôi phục), nên
     * không thể giới hạn chỉ tìm tenant đang ACTIVE.
     * - Q2: "Active resources" ở STEP 2 chỉ định nghĩa mơ hồ là "jobs, definitions"
     * — chưa rõ chính xác điều kiện nào coi là "active": ReportJob đang ở state nào
     * (PENDING/PROCESSING/RETRYING) thì coi là active, COMPLETED/FAILED/DEAD_LETTER
     * thì không tính? ReportDefinition có field "active/inactive" riêng hay chỉ cần
     * tồn tại là tính?
     * -> Đề xuất: cần ReportJobRepository/ReportDefinitionRepository (hiện đang
     * comment-out) cung cấp method kiểu existsByTenantIdAndStatusIn(tenantId,
     * NON_TERMINAL_STATUSES) cho job, và existsByTenantIdAndIsActiveTrue cho
     * definition (nếu definition có versioning/soft-disable). Đề xuất tạm coi
     * non-terminal job states = {PENDING, PROCESSING, RETRYING} là "active"; cần
     * bạn xác nhận state machine đầy đủ của ReportJobEntity (chưa thấy trong
     * repomix hiện tại) trước khi chốt.
     * - Q3: STEP 2 chỉ check khi chuyển sang DEACTIVATED, vậy chuyển sang SUSPENDED
     * có cần ràng buộc gì không (vd: có chặn job đang chạy dở không, hay SUSPENDED
     * chỉ chặn request mới mà vẫn cho job hiện tại chạy tiếp)?
     * -> Đề xuất: SUSPENDED không cần check active resources (cho phép suspend
     * ngay, job đang chạy dở vẫn tiếp tục tới khi xong) — đây là khác biệt nghiệp
     * vụ quan trọng giữa SUSPENDED (tạm dừng nhận mới) và DEACTIVATED (đóng hẳn,
     * đòi hỏi sạch tài nguyên). Cần xác nhận đúng ý đồ.
     * - Q4: request.reason là optional (không có @NotBlank) — nếu null thì audit
     * log ghi gì?
     * -> Đề xuất: nếu reason null, lưu audit log với reason = "N/A" hoặc để null
     * tuỳ theo cách AuditLogEntity xử lý field optional; không nên throw lỗi vì DTO
     * đã chủ động không bắt buộc field này.
     * - Q5: Khi status hiện tại == request.status (no-op update, vd ACTIVE ->
     * ACTIVE), có nên throw lỗi, hay coi là idempotent và vẫn ghi audit log như
     * bình thường?
     * -> Đề xuất: coi là idempotent, vẫn update + ghi audit log bình thường (đơn
     * giản hoá logic, không cần thêm nhánh đặc biệt) — trừ khi bạn muốn tối ưu để
     * tránh audit log rác cho no-op.
     */
    @Transactional
    public TenantResponse updateTenantStatus(UUID tenantId, UpdateTenantStatusRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
