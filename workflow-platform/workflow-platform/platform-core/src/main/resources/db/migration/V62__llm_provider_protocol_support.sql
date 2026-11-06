-- V62: Mở rộng danh sách provider được phép cho LLM config
-- để hỗ trợ thêm Gemini (Google) và Anthropic (Claude).
--
-- Đây là thay đổi CHỈ mở rộng — không xoá dữ liệu, không đổi schema.

ALTER TABLE llm_provider_configs
    DROP CONSTRAINT IF EXISTS chk_lpc_provider;

ALTER TABLE llm_provider_configs
    ADD CONSTRAINT chk_lpc_provider CHECK (
        provider IN (
            'openai',
            'openai-compatible',
            'deepseek',
            'gemini',
            'google',
            'anthropic',
            'claude',
            'ollama',
            'azure-openai',
            'custom'
        )
    );

COMMENT ON CONSTRAINT chk_lpc_provider ON llm_provider_configs IS
    'Whitelist provider ids — đồng bộ với LlmProtocolResolver ở BE và llm-provider-profiles.ts ở FE';