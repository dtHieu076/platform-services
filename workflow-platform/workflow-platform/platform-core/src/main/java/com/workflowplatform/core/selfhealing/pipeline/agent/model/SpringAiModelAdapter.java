package com.workflowplatform.core.selfhealing.pipeline.agent.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.security.crypto.ApiKeyCipher;
import com.workflowplatform.core.selfhealing.domain.entity.LlmProviderConfigEntity;
import com.workflowplatform.core.selfhealing.pipeline.agent.tool.AgentTool;
import com.workflowplatform.core.selfhealing.repository.LlmProviderConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.chat.model.*;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpringAiModelAdapter implements AgentModelPort {

    private final LlmProviderConfigRepository configs;
    private final ApiKeyCipher cipher;
    private final ObjectMapper objectMapper;
    private final LlmProtocolResolver protocolResolver;

    private final Map<UUID, Cached> cache = new ConcurrentHashMap<>();

    // ═══════════════════════════════════════════════════════════
    // CHAT — agent runtime
    // ═══════════════════════════════════════════════════════════

    @Override
    public ModelTurn chat(ModelRequest req) throws ModelException {
        LlmProviderConfigEntity cfg = configs.findById(req.providerConfigId())
                .orElseThrow(() -> new ModelException(ModelException.Kind.AUTH,
                        "provider config not found", null));

        ChatClient client = resolveClient(cfg);

        List<org.springframework.ai.chat.messages.Message> msgs = req.messages().stream()
                .map(this::toSpringMessage)
                .collect(Collectors.toList());

        List<ToolCallback> callbacks = req.toolSpecs().stream()
                .map(this::toToolCallback)
                .toList();

        OpenAiChatOptions opts = OpenAiChatOptions.builder()
                .toolCallbacks(callbacks)
                .internalToolExecutionEnabled(false)
                .temperature(cfg.getTemperature() == null ? 0.2 : cfg.getTemperature().doubleValue())
                .maxTokens(cfg.getMaxTokens())
                .build();

        long start = System.nanoTime();
        try {
            ChatResponse response = client.prompt(new Prompt(msgs, opts)).call().chatResponse();
            long latency = (System.nanoTime() - start) / 1_000_000L;
            return toModelTurn(response, latency, cfg);
        } catch (ResourceAccessException ex) {
            throw new ModelException(ModelException.Kind.TIMEOUT, "timeout", ex);
        } catch (RuntimeException ex) {
            throw classify(ex);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PROBE — test connection (không cache)
    // ═══════════════════════════════════════════════════════════

    @Override
    public ProbeResult probe(ProbeRequest req) {
        long start = System.currentTimeMillis();
        try {
            var model = buildChatModel(
                    req.provider(),
                    req.baseUrl(),
                    req.apiKey(),
                    req.model(),
                    req.temperature(),
                    50);

            model.call(new Prompt(List.of(new UserMessage("Return exactly: {\"ok\":true}"))));
            return new ProbeResult(true, System.currentTimeMillis() - start, null, null);

        } catch (HttpStatusCodeException ex) {
            return new ProbeResult(false, System.currentTimeMillis() - start,
                    "HTTP_" + ex.getStatusCode().value(),
                    sanitize(ex.getResponseBodyAsString()));
        } catch (RuntimeException ex) {
            return new ProbeResult(false, System.currentTimeMillis() - start,
                    ex.getClass().getSimpleName(),
                    sanitize(ex.getMessage()));
        }
    }

    public void invalidate(UUID providerId) {
        if (providerId != null) {
            cache.remove(providerId);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // HELPER — nguồn duy nhất build ChatModel (dùng cả chat + probe)
    // ═══════════════════════════════════════════════════════════

    private OpenAiChatModel buildChatModel(
            String provider,
            String baseUrl,
            String apiKey,
            String model,
            Double temperature,
            Integer maxTokens) {

        LlmProtocolResolver.ProtocolConfig proto = protocolResolver.resolve(provider);

        String effectiveBase = protocolResolver.effectiveBaseUrl(provider, baseUrl);
        if (effectiveBase == null || effectiveBase.isBlank()) {
            throw new IllegalStateException(
                    "Base URL chưa được cấu hình cho provider '" + provider
                            + "'. Vui lòng nhập base URL trong LLM provider config.");
        }

        String effectiveKey = (apiKey == null || apiKey.isBlank())
                ? "dummy-key"
                : apiKey;

        var api = OpenAiApi.builder()
                .baseUrl(effectiveBase)
                .apiKey(effectiveKey)
                .completionsPath(proto.completionsPath())
                .build();

        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(model)
                        .temperature(temperature == null ? 0.2 : temperature)
                        .maxTokens(maxTokens)
                        .build())
                .build();
    }

    private ChatClient resolveClient(LlmProviderConfigEntity cfg) {
        Cached c = cache.get(cfg.getId());
        if (c != null && c.matches(cfg)) {
            return c.client();
        }

        String apiKey = safeDecrypt(cfg.getApiKeyEncrypted());
        var model = buildChatModel(
                cfg.getProvider(),
                cfg.getBaseUrl(),
                apiKey,
                cfg.getModel(),
                cfg.getTemperature() == null ? 0.2 : cfg.getTemperature().doubleValue(),
                cfg.getMaxTokens());

        ChatClient client = ChatClient.builder(model).build();
        cache.put(cfg.getId(), new Cached(cfg, client));
        return client;
    }

    // ═══════════════════════════════════════════════════════════
    // BELOW — giữ NGUYÊN các method cũ
    // ═══════════════════════════════════════════════════════════

    private ToolCallback toToolCallback(AgentTool.ToolSpec spec) {
        String jsonSchema = CanonicalJson.write(spec.inputSchema());
        @SuppressWarnings("unchecked")
        Function<Map<String, Object>, Object> noopFn = (Function<Map<String, Object>, Object>) args -> null;
        return FunctionToolCallback.builder(spec.name(), noopFn)
                .description(spec.description())
                .inputType(Map.class)
                .inputSchema(jsonSchema)
                .build();
    }

    private ModelTurn toModelTurn(
            ChatResponse response, long latency, LlmProviderConfigEntity cfg) {
        if (response == null || response.getResult() == null) {
            return new ModelTurn(null, List.of(), 0, 0, latency,
                    cfg.getProvider(), cfg.getModel());
        }
        AssistantMessage msg = response.getResult().getOutput();
        List<ToolCallRequest> calls = new ArrayList<>();
        if (msg.getToolCalls() != null) {
            for (var tc : msg.getToolCalls()) {
                Map<String, Object> args;
                try {
                    args = objectMapper.readValue(tc.arguments(),
                            new TypeReference<Map<String, Object>>() {
                            });
                } catch (Exception e) {
                    args = Map.of();
                }
                String id = (tc.id() == null || tc.id().isBlank())
                        ? "call_" + UUID.randomUUID().toString().substring(0, 8)
                        : tc.id();
                calls.add(new ToolCallRequest(id, tc.name(), args));
            }
        }
        var usage = response.getMetadata().getUsage();
        int pin = usage == null || usage.getPromptTokens() == null
                ? 0
                : usage.getPromptTokens().intValue();
        int pout = usage == null || usage.getCompletionTokens() == null
                ? 0
                : usage.getCompletionTokens().intValue();
        return new ModelTurn(msg.getText(), calls, pin, pout, latency,
                cfg.getProvider(), cfg.getModel(), cachedTokens(usage));
    }

    private static final Pattern STATUS_PREFIX = Pattern.compile("^\\s*(?:HTTP[_ ]?)?(\\d{3})\\s*[-:]");
    private static final Pattern RETRY_IN = Pattern.compile("try again in\\s+(?:(\\d+)m)?\\s*([0-9.]+)(ms|s)");

    private ModelException classify(RuntimeException ex) {
        int status = -1;
        String body = String.valueOf(ex.getMessage());
        long retryMs = 0;
        StringBuilder causeChain = new StringBuilder();

        for (Throwable t = ex; t != null; t = t.getCause()) {
            causeChain.append(t.getClass().getSimpleName()).append("(")
                    .append(t.getMessage()).append(") <- ");

            if (t instanceof HttpStatusCodeException h) {
                status = h.getStatusCode().value();
                body = h.getResponseBodyAsString();
                String ra = h.getResponseHeaders() == null ? null
                        : h.getResponseHeaders().getFirst("retry-after");
                if (ra != null) {
                    try {
                        retryMs = (long) (Double.parseDouble(ra) * 1000);
                    } catch (NumberFormatException ignored) {
                    }
                }
                break;
            }
            Matcher m = t.getMessage() == null
                    ? null
                    : STATUS_PREFIX.matcher(t.getMessage());
            if (status < 0 && m != null && m.find()) {
                status = Integer.parseInt(m.group(1));
                body = t.getMessage();
            }
        }
        if (retryMs == 0) {
            retryMs = parseRetryMs(body);
        }

        ModelException.Kind kind;
        if (body.contains("tool_use_failed")
                || body.contains("tool call validation failed")) {
            kind = ModelException.Kind.TOOL_ARGS_INVALID;
        } else if (status == 404 || body.contains("model_not_found")
                || body.contains("is not found for API version")) {
            kind = ModelException.Kind.MODEL_NOT_FOUND;
        } else if (status == 429 || body.contains("rate_limit_exceeded")) {
            kind = ModelException.Kind.RATE_LIMIT;
        } else {
            kind = switch (status) {
                case 401, 403 -> ModelException.Kind.AUTH;
                case 413 -> ModelException.Kind.CONTEXT_TOO_LONG;
                default -> status >= 500
                        ? ModelException.Kind.PROVIDER_5XX
                        : ModelException.Kind.UNKNOWN;
            };
        }
        log.warn("llm_call_failed status={} kind={} body={} causeChain={}",
                status, kind, sanitize(body), causeChain);
        return new ModelException(kind, "HTTP_" + status + ": " + sanitize(body), ex, retryMs);
    }

    private static long parseRetryMs(String body) {
        Matcher m = RETRY_IN.matcher(body == null ? "" : body);
        if (!m.find())
            return 0;
        double v = Double.parseDouble(m.group(2));
        long ms = "ms".equals(m.group(3)) ? (long) v : (long) (v * 1000);
        if (m.group(1) != null) {
            ms += Long.parseLong(m.group(1)) * 60_000L;
        }
        return ms;
    }

    private static int cachedTokens(org.springframework.ai.chat.metadata.Usage usage) {
        try {
            if (usage != null && usage.getNativeUsage() instanceof OpenAiApi.Usage u
                    && u.promptTokensDetails() != null
                    && u.promptTokensDetails().cachedTokens() != null) {
                return u.promptTokensDetails().cachedTokens();
            }
        } catch (RuntimeException ignored) {
        }
        return 0;
    }

    private org.springframework.ai.chat.messages.Message toSpringMessage(
            AgentModelPort.Message m) {
        String text = m.content() == null ? "" : m.content();
        return switch (m.role()) {
            case "system" -> new SystemMessage(text);
            case "assistant" -> m.toolCalls().isEmpty()
                    ? new AssistantMessage(text)
                    : new AssistantMessage(text, Map.of(), m.toolCalls().stream()
                            .map(c -> new AssistantMessage.ToolCall(
                                    c.callId(), "function", c.name(),
                                    CanonicalJson.write(c.args())))
                            .toList());
            case "tool" -> new ToolResponseMessage(List.of(
                    new ToolResponseMessage.ToolResponse(
                            m.toolCallId(), m.toolName(), text)));
            default -> new UserMessage(text);
        };
    }

    private String safeDecrypt(String s) {
        if (s == null || s.isBlank())
            return null;
        try {
            return cipher.decrypt(s);
        } catch (RuntimeException e) {
            log.warn("decrypt_failed");
            return null;
        }
    }

    private static String sanitize(String s) {
        return s == null ? null
                : s.replaceAll("([?&]key=)[A-Za-z0-9_\\-]+", "$1***")
                        .replaceAll("(Bearer\\s+)[A-Za-z0-9._\\-]+", "$1***");
    }

    private record Cached(LlmProviderConfigEntity cfg, ChatClient client) {
        boolean matches(LlmProviderConfigEntity o) {
            return Objects.equals(cfg.getUpdatedAt(), o.getUpdatedAt())
                    && Objects.equals(cfg.getProvider(), o.getProvider())
                    && Objects.equals(cfg.getBaseUrl(), o.getBaseUrl())
                    && Objects.equals(cfg.getModel(), o.getModel())
                    && Objects.equals(cfg.getApiKeyEncrypted(), o.getApiKeyEncrypted())
                    && cfg.getTimeoutMs() == o.getTimeoutMs();
        }
    }
}