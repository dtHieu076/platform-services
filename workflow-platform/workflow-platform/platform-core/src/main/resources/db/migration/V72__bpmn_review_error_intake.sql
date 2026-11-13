-- Cho phép review tồn tại mà không gắn với process definition/version đã deploy.
ALTER TABLE bpmn_reviews ALTER COLUMN process_definition_id DROP NOT NULL;
ALTER TABLE bpmn_reviews ALTER COLUMN process_definition_version_id DROP NOT NULL;

ALTER TABLE bpmn_reviews ADD COLUMN bpmn_process_key VARCHAR(255);
ALTER TABLE bpmn_reviews ADD COLUMN raw_bpmn_xml TEXT;
ALTER TABLE bpmn_reviews ADD COLUMN raw_bpmn_hash VARCHAR(64);
ALTER TABLE bpmn_reviews ADD COLUMN error_context_json JSONB;

CREATE INDEX idx_bpmn_reviews_error_intake
    ON bpmn_reviews (environment_id, trigger, raw_bpmn_hash, created_at)
    WHERE raw_bpmn_hash IS NOT NULL;