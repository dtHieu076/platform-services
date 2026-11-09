/**
 * Registry mô tả capability của từng LLM provider.
 *
 * <p><b>Đồng bộ với:</b> {@code LlmProtocolResolver} (BE) + {@code V68} migration.
 *
 * <p><b>Quy ước base URL:</b> KHÔNG có path completions ở cuối.
 * BE resolver tự ghép path phù hợp (vd: Gemini dùng /v1beta/openai/chat/completions).
 * Nếu user paste base URL có /v1, backend sẽ strip — nhưng form khuyến khích nhập đúng.
 */
export interface LlmProviderProfile {
  readonly id: string;
  readonly displayName: string;
  /** '' = bắt buộc user nhập. Có giá trị = có thể để trống dùng default. */
  readonly defaultBaseUrl: string;
  /** false → Ollama / LM Studio / vLLM không yêu cầu key. */
  readonly apiKeyRequired: boolean;
  /** true → form hiện dấu * và validation bắt buộc. */
  readonly baseUrlRequired: boolean;
  readonly defaultModel: string;
  /** Chỉ là gợi ý trong `<datalist>`, user vẫn có thể gõ tên khác. */
  readonly modelSuggestions: readonly string[];
}

export const LLM_PROVIDER_PROFILES: readonly LlmProviderProfile[] = [
  {
    id: 'openai',
    displayName: 'OpenAI',
    defaultBaseUrl: 'https://api.openai.com',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'gpt-4o-mini',
    modelSuggestions: ['gpt-4o', 'gpt-4o-mini', 'gpt-4.1', 'gpt-4-turbo', 'o1', 'o3-mini'],
  },
  {
    id: 'deepseek',
    displayName: 'DeepSeek',
    defaultBaseUrl: 'https://api.deepseek.com',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'deepseek-chat',
    modelSuggestions: ['deepseek-chat', 'deepseek-reasoner'],
  },
  {
    id: 'groq',
    displayName: 'Groq',
    defaultBaseUrl: 'https://api.groq.com/openai',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'llama-3.3-70b-versatile',
    modelSuggestions: [
      'llama-3.3-70b-versatile',
      'llama-3.1-70b-versatile',
      'llama-3.1-8b-instant',
      'mixtral-8x7b-32768',
      'gemma2-9b-it',
      'openai/gpt-oss-120b',
    ],
  },
  {
    id: 'gemini',
    displayName: 'Google Gemini',
    defaultBaseUrl: 'https://generativelanguage.googleapis.com',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'gemini-2.5-flash',
    modelSuggestions: ['gemini-2.5-flash', 'gemini-2.5-pro', 'gemini-2.0-flash', 'gemini-2.5-flash-lite'],
  },
  {
    id: 'anthropic',
    displayName: 'Anthropic Claude',
    defaultBaseUrl: 'https://api.anthropic.com',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'claude-3-5-sonnet-20241022',
    modelSuggestions: ['claude-3-5-sonnet-20241022', 'claude-3-5-haiku-20241022', 'claude-3-opus-20240229'],
  },
  {
    id: 'mistral',
    displayName: 'Mistral AI',
    defaultBaseUrl: 'https://api.mistral.ai',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'mistral-large-latest',
    modelSuggestions: ['mistral-large-latest', 'mistral-small-latest', 'codestral-latest'],
  },
  {
    id: 'xai',
    displayName: 'xAI (Grok)',
    defaultBaseUrl: 'https://api.x.ai',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'grok-2-1212',
    modelSuggestions: ['grok-2-1212', 'grok-2-vision-1212', 'grok-beta'],
  },
  {
    id: 'ollama',
    displayName: 'Ollama (local)',
    defaultBaseUrl: 'http://localhost:11434',
    apiKeyRequired: false,
    baseUrlRequired: false,
    defaultModel: 'llama3.1',
    modelSuggestions: ['llama3.1', 'llama3.2', 'qwen2.5', 'mistral', 'codellama', 'gemma2'],
  },
  {
    id: 'lmstudio',
    displayName: 'LM Studio (local)',
    defaultBaseUrl: 'http://localhost:1234',
    apiKeyRequired: false,
    baseUrlRequired: false,
    defaultModel: 'local-model',
    modelSuggestions: [],
  },
  {
    id: 'vllm',
    displayName: 'vLLM (local)',
    defaultBaseUrl: 'http://localhost:8000',
    apiKeyRequired: false,
    baseUrlRequired: false,
    defaultModel: 'meta-llama/Llama-3.1-8B-Instruct',
    modelSuggestions: [],
  },
  {
    id: 'azure-openai',
    displayName: 'Azure OpenAI',
    defaultBaseUrl: '',
    apiKeyRequired: true,
    baseUrlRequired: true,
    defaultModel: '',
    modelSuggestions: [],
  },
  {
    id: 'custom',
    displayName: 'Custom (OpenAI-compatible)',
    defaultBaseUrl: '',
    apiKeyRequired: false,
    baseUrlRequired: true,
    defaultModel: '',
    modelSuggestions: [],
  },
];

export function findProfile(providerId: string | null | undefined): LlmProviderProfile {
  if (!providerId) return LLM_PROVIDER_PROFILES[0];
  return LLM_PROVIDER_PROFILES.find((p) => p.id === providerId) ?? LLM_PROVIDER_PROFILES[0];
}
