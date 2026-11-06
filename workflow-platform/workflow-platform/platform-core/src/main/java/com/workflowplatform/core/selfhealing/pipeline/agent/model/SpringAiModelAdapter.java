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
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/*
Spring AI chỉ dùng để gọi model. internalToolExecution = false (runner tự chạy tool).
Schema tool lấy trực tiếp từ AgentTool.ToolSpec.inputSchema().
*/

@Slf4j
@Component
@RequiredArgsConstructor
public class SpringAiModelAdapter implements AgentModelPort {

    private final LlmProviderConfigRepository configs;
    private final ApiKeyCipher cipher;
    private final ObjectMapper objectMapper;
    private final Map<UUID, Cached> cache = new ConcurrentHashMap<>();

    @Override
    public ModelTurn chat(ModelRequest req) throws ModelException {
        LlmProviderConfigEntity cfg = configs.findById(req.providerConfigId())
                .orElseThrow(() -> new ModelException(ModelException.Kind.AUTH,
                        "provider config not found", null));

        ChatClient client = resolveClient(cfg);

        List<org.springframework.ai.chat.messages.Message> msgs = req.messages().stream()
                .map(m -> (org.springframework.ai.chat.messages.Message) switch (m.role()) {
                    case "system" -> new SystemMessage(m.content());
                    case "assistant" -> new AssistantMessage(m.content());
                    default -> new UserMessage(m.content());
                })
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
        } catch (HttpStatusCodeException ex) {
            throw classifyHttp(ex);
        } catch (ResourceAccessException ex) {
            throw new ModelException(ModelException.Kind.TIMEOUT, "timeout", ex);
        } catch (RuntimeException ex) {
            throw new ModelException(ModelException.Kind.UNKNOWN, ex.getMessage(), ex);
        }
    }

    @Override
    public ProbeResult probe(ProbeRequest req) {
        long start = System.currentTimeMillis();
        try {
            var model = OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder()
                            .baseUrl(req.baseUrl())
                            .apiKey(req.apiKey())
                            .build())
                    .defaultOptions(OpenAiChatOptions.builder()
                            .model(req.model())
                            .temperature(req.temperature())
                            .maxTokens(50)
                            .build())
                    .build();
            model.call(new Prompt(List.of(new UserMessage("Return exactly: {\"ok\":true}"))));
            return new ProbeResult(true, System.currentTimeMillis() - start, null, null);
        } catch (HttpStatusCodeException ex) {
            return new ProbeResult(false, System.currentTimeMillis() - start,
                    "HTTP_" + ex.getStatusCode().value(),
                    sanitize(ex.getResponseBodyAsString()));
        } catch (RuntimeException ex) {
            return new ProbeResult(false, System.currentTimeMillis() - start,
                    ex.getClass().getSimpleName(), sanitize(ex.getMessage()));
        }
    }

    public void invalidate(UUID providerId) {
        if (providerId != null)
            cache.remove(providerId);
    }

    private ChatClient resolveClient(LlmProviderConfigEntity cfg) {
        Cached c = cache.get(cfg.getId());
        if (c != null && c.matches(cfg))
            return c.client();
        String apiKey = safeDecrypt(cfg.getApiKeyEncrypted());
        var model = OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(cfg.getBaseUrl())
                        .apiKey(apiKey)
                        .build())
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(cfg.getModel())
                        .temperature(cfg.getTemperature() == null ? 0.2 : cfg.getTemperature().doubleValue())
                        .maxTokens(cfg.getMaxTokens())
                        .build())
                .build();

        ChatClient client = ChatClient.builder(model).build();
        cache.put(cfg.getId(), new Cached(cfg, client));
        return client;
    }

    private ToolCallback toToolCallback(AgentTool.ToolSpec spec) {
        String jsonSchema = spec.inputSchema() == null ? "{}" : spec.inputSchema().toString();
        @SuppressWarnings("unchecked")
        Function<Map<String, Object>, Object> noopFn = (Function<Map<String, Object>, Object>) args -> null;
        return FunctionToolCallback.builder(spec.name(), noopFn)
                .description(spec.description())
                .inputSchema(jsonSchema)
                .build();
    }

    private ModelTurn toModelTurn(ChatResponse response, long latency,
            LlmProviderConfigEntity cfg) {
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
                calls.add(new ToolCallRequest(tc.id(), tc.name(), args));
            }
        }
        var usage = response.getMetadata().getUsage();
        int pin = usage == null || usage.getPromptTokens() == null ? 0 : usage.getPromptTokens().intValue();
        int pout = usage == null || usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens().intValue();
        return new ModelTurn(msg.getText(), calls, pin, pout, latency,
                cfg.getProvider(), cfg.getModel());
    }

    private ModelException classifyHttp(HttpStatusCodeException ex) {
        int s = ex.getStatusCode().value();
        var kind = switch (s) {
            case 401, 403 -> ModelException.Kind.AUTH;
            case 429 -> ModelException.Kind.RATE_LIMIT;
            case 413 -> ModelException.Kind.CONTEXT_TOO_LONG;
            default -> s >= 500 ? ModelException.Kind.PROVIDER_5XX : ModelException.Kind.UNKNOWN;
        };
        return new ModelException(kind, "HTTP_" + s + ": " + sanitize(ex.getResponseBodyAsString()), ex);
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