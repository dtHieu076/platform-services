-- V68: Mở rộng whitelist provider để hỗ trợ toàn bộ provider OpenAI-compatible.
-- Thêm: groq, mistral, xai, together, fireworks, lmstudio, vllm.
--
-- Đồng bộ với LlmProtocolResolver (BE) và LLM_PROVIDER_PROFILES (FE).

ALTER TABLE llm_provider_configs DROP CONSTRAINT IF EXISTS chk_lpc_provider;

ALTER TABLE llm_provider_configs ADD CONSTRAINT chk_lpc_provider CHECK (
    provider IN (
        -- Tier 1: native OpenAI-compat
        'openai',
        'openai-compatible',
        'deepseek',
        'groq',
        'mistral',
        'xai',
        'together',
        'fireworks',
        -- Tier 2: OpenAI-compat endpoint
        'gemini',
        'google',
        'anthropic',
        'claude',
        -- Tier 3: local inference
        'ollama',
        'lmstudio',
        'vllm',
        -- Tier 4: special
        'azure-openai',
        'custom'
    )
);

COMMENT ON CONSTRAINT chk_lpc_provider ON llm_provider_configs IS
    'Whitelist provider ids — đồng bộ với LlmProtocolResolver (BE) và llm-provider-profiles.ts (FE)';

-- ─── OpenAI ───
UPDATE llm_provider_configs
SET base_url = 'https://api.openai.com'
WHERE provider IN ('openai', 'openai-compatible')
  AND base_url IN ('https://api.openai.com/v1', 'https://api.openai.com/v1/');

-- ─── DeepSeek ───
UPDATE llm_provider_configs
SET base_url = 'https://api.deepseek.com'
WHERE provider = 'deepseek'
  AND base_url IN ('https://api.deepseek.com/v1', 'https://api.deepseek.com/v1/');

-- ─── Gemini / Google ───
UPDATE llm_provider_configs
SET base_url = 'https://generativelanguage.googleapis.com'
WHERE provider IN ('gemini', 'google')
  AND (base_url LIKE 'https://generativelanguage.googleapis.com/v1beta%'
       OR base_url LIKE 'https://generativelanguage.googleapis.com/v1beta%');

-- ─── Anthropic / Claude ───
UPDATE llm_provider_configs
SET base_url = 'https://api.anthropic.com'
WHERE provider IN ('anthropic', 'claude')
  AND base_url IN ('https://api.anthropic.com/v1', 'https://api.anthropic.com/v1/');

-- ─── Ollama ───
UPDATE llm_provider_configs
SET base_url = 'http://localhost:11434'
WHERE provider = 'ollama'
  AND base_url IN ('http://localhost:11434/v1', 'http://localhost:11434/v1/');

-- ─── Groq (nếu user đã lưu với provider custom nhưng base URL là Groq) ───
UPDATE llm_provider_configs
SET base_url = 'https://api.groq.com/openai'
WHERE provider IN ('custom', 'openai-compatible')
  AND base_url IN ('https://api.groq.com/openai/v1', 'https://api.groq.com/openai/v1/');

-- ─── Warning nếu có provider lạ còn suffix /v1 ───
DO $$
DECLARE
    bad_count INT;
BEGIN
    SELECT COUNT(*) INTO bad_count
    FROM llm_provider_configs
    WHERE deleted_at IS NULL
      AND (
          base_url LIKE '%/v1' OR base_url LIKE '%/v1/'
          OR base_url LIKE '%/v1beta' OR base_url LIKE '%/v1beta/'
      );

    IF bad_count > 0 THEN
        RAISE NOTICE
            'V69: còn % provider có base_url kết thúc bằng /v1 hoặc /v1beta '
            '(không nằm trong whitelist migration). Kiểm tra thủ công '
            'hoặc dùng UI để normalize.', bad_count;
    END IF;
END $$;