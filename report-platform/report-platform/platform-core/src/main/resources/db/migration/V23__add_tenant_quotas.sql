-- Path: report-platform/platform-core/src/main/resources/db/migration/V23__add_tenant_quotas.sql

ALTER TABLE tenant
ADD COLUMN IF NOT EXISTS request_rate_limit_per_min INT NOT NULL DEFAULT 120,
ADD COLUMN IF NOT EXISTS max_concurrent_jobs INT NOT NULL DEFAULT 20,
ADD COLUMN IF NOT EXISTS max_jobs_per_day INT NOT NULL DEFAULT 5000;

COMMENT ON COLUMN tenant.request_rate_limit_per_min IS 'Giới hạn số lượng yêu cầu tối đa của tenant trong một phút';
COMMENT ON COLUMN tenant.max_concurrent_jobs IS 'Số lượng tiến trình in báo cáo đồng thời tối đa của tenant';
COMMENT ON COLUMN tenant.max_jobs_per_day IS 'Số lượng yêu cầu in báo cáo tối đa của tenant trong một ngày';