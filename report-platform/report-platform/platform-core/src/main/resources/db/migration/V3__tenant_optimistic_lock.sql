-- platform-core/src/main/resources/db/migration/V3__tenant_optimistic_lock.sql
-- =============================================================================
-- V3__tenant_optimistic_lock.sql
-- US-05 — Thêm optimistic locking cho tenant (ràng buộc concurrency).
-- Phạm vi A2: CHỈ bảng tenant (mở rộng dần sang bảng khác ở phase sau).
-- Chạy sau V2__ep001_schema_alignment.
-- =============================================================================

-- Cột version cho @Version (JPA/Hibernate). Dữ liệu cũ mặc định 0.
ALTER TABLE tenant
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;