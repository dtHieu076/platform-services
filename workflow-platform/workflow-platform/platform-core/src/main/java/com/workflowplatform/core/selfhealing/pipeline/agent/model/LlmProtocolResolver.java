package com.workflowplatform.core.selfhealing.pipeline.agent.model;

import org.springframework.stereotype.Component;
import java.util.Locale;

/**
 * Registry ánh xạ provider id → (base URL mặc định, path chat completions).
 *
 * <p>Spring AI {@link org.springframework.ai.openai.api.OpenAiApi} mặc định gọi
 * {@code baseUrl + /v1/chat/completions}. Đây là pattern của OpenAI, nhưng hầu hết
 * provider khác (Gemini, Groq, DeepSeek, Anthropic...) dùng path khác. Class này
 * là single source of truth cho việc map này.
 *
 * <p><b>Quy ước:</b>
 * <ul>
 *   <li>{@code defaultBaseUrl} = scheme + host + (optional prefix), KHÔNG bao gồm path completions.</li>
 *   <li>{@code completionsPath} = path đầy đủ, bắt đầu bằng {@code /}.</li>
 *   <li>{@code requiresApiKey} = false cho Ollama / LM Studio / vLLM.</li>
 * </ul>
 *
 * <p><b>Không bao gồm:</b> Azure OpenAI (cần {@code AzureOpenAiChatModel} riêng vì
 * template {@code {deployment}} và query param {@code api-version}). Nếu user
 * chọn Azure, họ phải dùng provider {@code custom} với base URL đầy đủ hoặc cần
 * adapter riêng (ngoài scope refactor này).
 */
@Component
public class LlmProtocolResolver {

    public record ProtocolConfig(
            String defaultBaseUrl,
            String completionsPath,
            boolean requiresApiKey) {
    }

    /**
     * Các suffix path phổ biến mà user có thể paste vào base URL do thói quen.
     * Strip chúng để tránh double path khi ghép với {@code completionsPath}.
     */
    private static final String[] KNOWN_TRAILING_PATHS = {
            "/v1/chat/completions",
            "/chat/completions",
            "/v1beta/openai/chat/completions",
            "/v1beta/openai",
            "/v1beta",
            "/v1"
    };

    public ProtocolConfig resolve(String provider) {
        String p = (provider == null) ? "custom" : provider.toLowerCase(Locale.ROOT);
        return switch (p) {
            case "openai" -> new ProtocolConfig(
                    "https://api.openai.com", "/v1/chat/completions", true);
            case "deepseek" -> new ProtocolConfig(
                    "https://api.deepseek.com", "/v1/chat/completions", true);
            case "groq" -> new ProtocolConfig(
                    "https://api.groq.com/openai", "/v1/chat/completions", true);
            case "mistral" -> new ProtocolConfig(
                    "https://api.mistral.ai", "/v1/chat/completions", true);
            case "xai" -> new ProtocolConfig(
                    "https://api.x.ai", "/v1/chat/completions", true);
            case "together" -> new ProtocolConfig(
                    "https://api.together.xyz", "/v1/chat/completions", true);
            case "fireworks" -> new ProtocolConfig(
                    "https://api.fireworks.ai/inference", "/v1/chat/completions", true);
            case "gemini", "google" -> new ProtocolConfig(
                    "https://generativelanguage.googleapis.com",
                    "/v1beta/openai/chat/completions", true);
            case "anthropic", "claude" -> new ProtocolConfig(
                    "https://api.anthropic.com", "/v1/chat/completions", true);
            case "ollama" -> new ProtocolConfig(
                    "http://localhost:11434", "/v1/chat/completions", false);
            case "lmstudio" -> new ProtocolConfig(
                    "http://localhost:1234", "/v1/chat/completions", false);
            case "vllm" -> new ProtocolConfig(
                    "http://localhost:8000", "/v1/chat/completions", false);
            case "azure-openai" ->
                // KHÔNG khuyến nghị dùng OpenAiApi cho Azure — dùng custom hoặc AzureOpenAiChatModel.
                new ProtocolConfig("", "/chat/completions", true);
            case "custom", "openai-compatible" -> new ProtocolConfig(
                    "", "/v1/chat/completions", false);
            default -> new ProtocolConfig(
                    "", "/v1/chat/completions", true);
        };
    }

    /**
     * Trả base URL hiệu lực: nếu user nhập thì dùng, không thì lấy default theo provider.
     * Defensive strip các suffix đã biết để tránh double path.
     */
    public String effectiveBaseUrl(String provider, String userInput) {
        if (userInput == null || userInput.isBlank()) {
            return resolve(provider).defaultBaseUrl();
        }
        return stripKnownTrailingPath(userInput.trim());
    }

    /**
     * Bỏ các suffix đã biết ({@code /v1}, {@code /v1beta}, {@code /chat/completions}...)
     * để tránh double path. Nếu URL là custom path lạ → không strip.
     */
    private static String stripKnownTrailingPath(String url) {
        String result = url.replaceAll("/+$", "");
        for (String suffix : KNOWN_TRAILING_PATHS) {
            if (result.endsWith(suffix)) {
                return result.substring(0, result.length() - suffix.length());
            }
        }
        return result;
    }
}