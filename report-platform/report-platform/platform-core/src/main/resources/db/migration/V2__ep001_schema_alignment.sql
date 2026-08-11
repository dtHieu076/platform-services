-- =============================================================================
-- V2__ep001_schema_alignment.sql
-- EP-001 (Tenant & Access Management) — Đồng bộ schema với đặc tả v2.0.
--
-- Gộp 2 thay đổi đã chốt (không sửa V1__baseline_v3 — migration bất biến):
--   DB-1: Thêm quota cấp Registration cho Consumer & Provider (US-07, US-10, US-17).
--   DB-2: Thêm expires_at + hỗ trợ trạng thái EXPIRED cho share_permission
--         (US-14 [BD-4], US-15, US-16).
--
-- Nguyên tắc: expand-contract / parallel-change.
--   - Cột mới NULLABLE → không phá vỡ dữ liệu hiện có.
--   - NULL mang nghĩa "dùng default toàn cục" (đọc từ platform_config — US-17).
--   - Không backfill cứng ở migration này; giá trị mặc định xử lý ở tầng ứng dụng.
--
-- Yêu cầu: Postgres 13+. Chạy sau V1__baseline_v3.
-- =============================================================================


-- =============================================================================
-- DB-1a · QUOTA CHO CONSUMER REGISTRATION
-- Spec US-07 / US-003: requestPerMinute, maxConcurrentJobs, maxJobsPerDay.
-- NULL = kế thừa default toàn cục (platform_config) hoặc quota cấp tenant.
-- =============================================================================
ALTER TABLE consumer_registration
    ADD COLUMN request_rate_limit_per_min INTEGER,
    ADD COLUMN max_concurrent_jobs        INTEGER,
    ADD COLUMN max_jobs_per_day           INTEGER;

-- Ràng buộc miền giá trị: nếu có nhập thì phải > 0 (cho phép NULL).
ALTER TABLE consumer_registration
    ADD CONSTRAINT ck_consumer_rate_limit_positive
        CHECK (request_rate_limit_per_min IS NULL OR request_rate_limit_per_min > 0),
    ADD CONSTRAINT ck_consumer_concurrent_positive
        CHECK (max_concurrent_jobs IS NULL OR max_concurrent_jobs > 0),
    ADD CONSTRAINT ck_consumer_jobs_per_day_positive
        CHECK (max_jobs_per_day IS NULL OR max_jobs_per_day > 0);


-- =============================================================================
-- DB-1b · QUOTA CHO PROVIDER REGISTRATION
-- Spec US-10 / US-002: pullPerMinute, maxPayloadSizeMb.
-- NULL = kế thừa default toàn cục (platform_config).
-- =============================================================================
ALTER TABLE provider_registration
    ADD COLUMN pull_rate_limit_per_min INTEGER,
    ADD COLUMN max_payload_size_mb     INTEGER;

ALTER TABLE provider_registration
    ADD CONSTRAINT ck_provider_pull_limit_positive
        CHECK (pull_rate_limit_per_min IS NULL OR pull_rate_limit_per_min > 0),
    ADD CONSTRAINT ck_provider_payload_size_positive
        CHECK (max_payload_size_mb IS NULL OR max_payload_size_mb > 0);


-- =============================================================================
-- DB-2 · SHARE PERMISSION — expires_at + trạng thái EXPIRED
-- Spec US-14 [BD-4]: expiresAt (NULL = vô thời hạn), CHẶN tạo với expiresAt quá khứ.
-- Spec US-15/US-16: quyền quá hạn coi như EXPIRED (đánh giá lazy qua Clock port).
-- =============================================================================

-- 2a. Cột hết hạn: NULL = vô thời hạn (US-14 Scenario 2).
ALTER TABLE share_permission
    ADD COLUMN expires_at TIMESTAMPTZ;

-- 2b. Cho phép trạng thái EXPIRED bên cạnh ACTIVE / REVOKED.
--     Cột status hiện là VARCHAR(16) không có CHECK ràng buộc giá trị,
--     nên chỉ cần thêm CHECK tường minh để bảo vệ dữ liệu ở tầng DB.
ALTER TABLE share_permission
    ADD CONSTRAINT ck_share_status_enum
        CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED'));

-- 2c. Chỉ mục phục vụ truy vấn quét quyền còn hiệu lực theo thời gian
--     (US-16 kiểm tra hiệu lực; hỗ trợ báo cáo/quét quyền sắp hết hạn).
CREATE INDEX idx_share_status_expires
    ON share_permission (status, expires_at);


-- =============================================================================
-- GHI CHÚ TRIỂN KHAI (không thực thi — chỉ tài liệu)
-- -----------------------------------------------------------------------------
-- 1. Migration này KHÔNG backfill giá trị quota cho các registration cũ:
--    dữ liệu cũ giữ NULL và sẽ đọc default toàn cục ở tầng ứng dụng (US-17).
-- 2. Trạng thái EXPIRED được đánh giá LAZY (so sánh expires_at với now() qua
--    Clock port) — migration này KHÔNG cập nhật hàng loạt các quyền đã quá hạn
--    sẵn có. Nếu cần "chốt" trạng thái để báo cáo nhất quán, chạy job backfill
--    riêng, KHÔNG nhồi vào migration schema này.
-- 3. Các thay đổi domain/entity/mapper tương ứng sẽ được xử lý ở bước code
--    theo đúng thứ tự nhóm (Consumer → Provider → Share Permission).
-- =============================================================================