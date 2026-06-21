-- V4: report_template
CREATE TABLE report_template (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                UUID         NOT NULL,
    file_storage_key         VARCHAR(512) NOT NULL,
    jrxml_checksum           VARCHAR(64)  NOT NULL,
    compiled_cache_key       VARCHAR(512),
    output_formats_supported JSONB        NOT NULL DEFAULT '["PDF"]',
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT fk_report_template_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenant (id)
);

CREATE INDEX idx_report_template_tenant_id ON report_template (tenant_id);
CREATE INDEX idx_report_template_jrxml_checksum ON report_template (jrxml_checksum);

COMMENT ON TABLE report_template IS 'Template JasperReports (.jrxml) thuá»™c 1 tenant';
COMMENT ON COLUMN report_template.file_storage_key IS 'ÄÆ°á»ng dáº«n .jrxml trÃªn Object Storage';
COMMENT ON COLUMN report_template.jrxml_checksum IS 'SHA-256 cá»§a file, dÃ¹ng Ä‘á»ƒ biáº¿t template Ä‘á»•i chÆ°a (phá»¥c vá»¥ cache compiled .jasper)';
COMMENT ON COLUMN report_template.compiled_cache_key IS 'Storage key cá»§a .jasper Ä‘Ã£ compile sáºµn (cache)';
COMMENT ON COLUMN report_template.output_formats_supported IS 'Máº£ng format: ["PDF","XLSX","HTML"]';