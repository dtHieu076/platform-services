/**
 * Registry mô tả capability của từng LLM provider.
 *
 * Phải đồng bộ với BE `LlmProtocolResolver` + `DEFAULT_BASE_URLS`.
 * Thêm provider mới: thêm 1 entry ở đây + 1 entry tương ứng ở BE.
 */
export interface LlmProviderProfile {
  readonly id: string;
  readonly displayName: string;
  /** '' = bắt buộc user nhập. Có giá trị = có thể để trống dùng default. */
  readonly defaultBaseUrl: string;
  /** false → Ollama / LM Studio / vLLM không yêu cầu key. */
  readonly apiKeyRequired: boolean;
  /** true → form hiện dấu * và validation bắt buộc. Thường = (defaultBaseUrl === ''). */
  readonly baseUrlRequired: boolean;
  readonly defaultModel: string;
  /** Chỉ là gợi ý trong `<datalist>`, user vẫn có thể gõ tên khác. */
  readonly modelSuggestions: readonly string[];
}

export const LLM_PROVIDER_PROFILES: readonly LlmProviderProfile[] = [
  {
    id: 'openai',
    displayName: 'OpenAI',
    defaultBaseUrl: 'https://api.openai.com/v1',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'gpt-4o-mini',
    modelSuggestions: ['gpt-4o', 'gpt-4o-mini', 'gpt-4.1', 'gpt-4-turbo', 'o1', 'o3-mini'],
  },
  {
    id: 'deepseek',
    displayName: 'DeepSeek',
    defaultBaseUrl: 'https://api.deepseek.com/v1',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'deepseek-chat',
    modelSuggestions: ['deepseek-chat', 'deepseek-reasoner'],
  },
  {
    id: 'gemini',
    displayName: 'Google Gemini',
    defaultBaseUrl: 'https://generativelanguage.googleapis.com/v1beta',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'gemini-2.5-flash',
    modelSuggestions: ['gemini-2.5-flash', 'gemini-2.5-pro', 'gemini-2.0-flash'],
  },
  {
    id: 'anthropic',
    displayName: 'Anthropic Claude',
    defaultBaseUrl: 'https://api.anthropic.com/v1',
    apiKeyRequired: true,
    baseUrlRequired: false,
    defaultModel: 'claude-3-5-sonnet-20241022',
    modelSuggestions: ['claude-3-5-sonnet-20241022', 'claude-3-5-haiku-20241022', 'claude-3-opus-20240229'],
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
    id: 'ollama',
    displayName: 'Ollama (local)',
    defaultBaseUrl: 'http://localhost:11434/v1',
    apiKeyRequired: false,
    baseUrlRequired: false,
    defaultModel: 'llama3.1',
    modelSuggestions: ['llama3.1', 'llama3.2', 'qwen2.5', 'mistral', 'codellama', 'gemma2'],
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
