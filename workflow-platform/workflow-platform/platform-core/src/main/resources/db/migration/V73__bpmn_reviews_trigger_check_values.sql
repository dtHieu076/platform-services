ALTER TABLE bpmn_reviews DROP CONSTRAINT IF EXISTS chk_bpmn_reviews_trigger;

ALTER TABLE bpmn_reviews
    ADD CONSTRAINT chk_bpmn_reviews_trigger
    CHECK (trigger IN (
        'AUTO_DEPLOY',
        'MANUAL',
        'VALIDATE_FAILED',
        'DEPLOY_FAILED',
        'SYNTAX_ERROR'
    ));