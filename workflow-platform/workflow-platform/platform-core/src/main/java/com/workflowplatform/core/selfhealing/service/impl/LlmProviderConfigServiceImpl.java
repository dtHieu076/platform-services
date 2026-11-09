package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.platform.security.crypto.ApiKeyCipher;
import com.workflowplatform.core.selfhealing.domain.entity.LlmProviderConfigEntity;
import com.workflowplatform.core.selfhealing.dto.request.CreateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.dto.request.TestLlmConnectionRequest;
import com.workflowplatform.core.selfhealing.dto.request.UpdateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.dto.response.LlmProviderConfigResponse;
import com.workflowplatform.core.selfhealing.dto.response.LlmTestConnectionResponse;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.AgentModelPort;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.LlmProtocolResolver;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.SpringAiModelAdapter;
import com.workflowplatform.core.selfhealing.repository.LlmProviderConfigRepository;
import com.workflowplatform.core.selfhealing.service.LlmProviderConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class LlmProviderConfigServiceImpl implements LlmProviderConfigService {

    /** Provider mà server không yêu cầu API key (local inference). */
    private static final Set<String> LOCAL_NO_KEY_PROVIDERS = Set.of("ollama", "lmstudio", "vllm");

    private final LlmProviderConfigRepository repo;
    private final ApiKeyCipher cipher;
    private final LlmProviderResolver resolver;
    private final LlmProtocolResolver protocolResolver;
    private final ClockPort clock;
    private final SpringAiModelAdapter modelAdapter;

    @Override
    @Transactional(readOnly = true)
    public List<LlmProviderConfigResponse> list(UUID environmentId) {
        return repo.findByEnvironmentIdAndDeletedAtIsNullOrderByCreatedAtDesc(environmentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LlmProviderConfigResponse get(UUID environmentId, UUID id) {
        return toResponse(loadOrThrow(environmentId, id));
    }

    @Override
    public LlmProviderConfigResponse create(
            UUID environmentId, CreateLlmProviderConfigRequest req, UUID actorId) {
        validateCreate(req);

        String provider = req.provider().trim().toLowerCase(Locale.ROOT);
        String baseUrl = resolveBaseUrl(provider, req.baseUrl());
        if (baseUrl == null || baseUrl.isBlank()) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "SELF_HEALING_LLM_BASE_URL_REQUIRED_FOR_" + provider.toUpperCase(Locale.ROOT));
        }

        String encryptedKey = null;
        String keyPrefix = null;
        if (req.apiKey() != null && !req.apiKey().isBlank()) {
            encryptedKey = cipher.encrypt(req.apiKey().trim());
            keyPrefix = derivePrefix(req.apiKey().trim());
        }

        Instant now = clock.now();
        LlmProviderConfigEntity e = LlmProviderConfigEntity.create(
                environmentId,
                req.name(),
                provider,
                baseUrl,
                req.model(),
                encryptedKey,
                keyPrefix,
                req.timeoutMs(),
                toBigDecimal(req.temperature()),
                req.maxTokens(),
                req.cacheEnabled(),
                req.enabled(),
                actorId,
                now);

        LlmProviderConfigEntity saved = repo.save(e);

        // Nếu chưa có active nào → tự động active config đầu tiên
        boolean hasActive = repo.findFirstByEnvironmentIdAndActiveTrueAndDeletedAtIsNull(environmentId).isPresent();
        if (!hasActive && saved.isEnabled()) {
            saved.activate(clock.now());
            saved = repo.save(saved);
            resolver.evict(environmentId);
            log.info(
                    "llm_provider_auto_activated env={} providerId={} name={}",
                    environmentId,
                    saved.getId(),
                    saved.getName());
        }

        // Cache ChatModel trong adapter phải bị invalidate khi có config mới
        modelAdapter.invalidate(saved.getId());
        resolver.evict(environmentId);
        return toResponse(saved);
    }

    @Override
    public LlmProviderConfigResponse update(
            UUID environmentId, UUID id, UpdateLlmProviderConfigRequest req, UUID actorId) {
        LlmProviderConfigEntity e = loadOrThrow(environmentId, id);
        Instant now = clock.now();

        if (req.name() != null && !req.name().isBlank())
            e.setName(req.name().trim());
        if (req.provider() != null && !req.provider().isBlank()) {
            e.setProvider(req.provider().trim().toLowerCase(Locale.ROOT));
        }
        if (req.baseUrl() != null)
            e.setBaseUrl(req.baseUrl().trim());
        if (req.model() != null && !req.model().isBlank())
            e.setModel(req.model().trim());
        if (req.apiKey() != null && !req.apiKey().isBlank()) {
            e.setApiKeyEncrypted(cipher.encrypt(req.apiKey().trim()));
            e.setApiKeyPrefix(derivePrefix(req.apiKey().trim()));
        }
        if (req.timeoutMs() != null && req.timeoutMs() > 0)
            e.setTimeoutMs(req.timeoutMs());
        if (req.temperature() != null)
            e.setTemperature(toBigDecimal(req.temperature()));
        if (req.maxTokens() != null)
            e.setMaxTokens(req.maxTokens());
        if (req.cacheEnabled() != null)
            e.setCacheEnabled(req.cacheEnabled());
        if (req.enabled() != null) {
            e.setEnabled(req.enabled());
            if (!req.enabled() && e.isActive()) {
                e.deactivate(now); // disable → clear active
            }
        }
        e.setUpdatedAt(now);
        LlmProviderConfigEntity saved = repo.save(e);

        modelAdapter.invalidate(id);
        resolver.evict(environmentId);
        return toResponse(saved);
    }

    @Override
    public void delete(UUID environmentId, UUID id, UUID actorId) {
        LlmProviderConfigEntity e = loadOrThrow(environmentId, id);
        e.softDelete(clock.now());
        repo.save(e);

        modelAdapter.invalidate(id);
        resolver.evict(environmentId);
    }

    @Override
    public LlmProviderConfigResponse activate(UUID environmentId, UUID id, UUID actorId) {
        LlmProviderConfigEntity e = loadOrThrow(environmentId, id);
        if (!e.isEnabled()) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "SELF_HEALING_LLM_CANNOT_ACTIVATE_DISABLED");
        }

        Instant now = clock.now();
        // Bước 1: clear mọi active trong env
        repo.deactivateAllInEnvironment(environmentId, now);
        // Bước 2: set active cho e
        e.activate(now);
        LlmProviderConfigEntity saved = repo.save(e);

        modelAdapter.invalidate(id);
        resolver.evict(environmentId);
        log.info(
                "llm_provider_activated env={} providerId={} name={} model={}",
                environmentId,
                saved.getId(),
                saved.getName(),
                saved.getModel());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LlmTestConnectionResponse testConnection(
            UUID environmentId, TestLlmConnectionRequest req) {

        String provider;
        String baseUrl;
        String model;
        String apiKey;
        int timeoutSecs;
        double temperature;

        boolean isEmptyBody = req == null || (req.apiKey() == null && req.model() == null && req.provider() == null);

        if (isEmptyBody) {
            LlmProviderConfigEntity cfg = resolver
                    .findActive(environmentId)
                    .orElseThrow(
                            () -> BusinessException.of(
                                    ErrorCode.VALIDATION_ERROR, "SELF_HEALING_NO_ACTIVE_LLM_CONFIG"));
            provider = cfg.getProvider();
            baseUrl = cfg.getBaseUrl();
            model = cfg.getModel();
            apiKey = safeDecrypt(cfg.getApiKeyEncrypted());
            timeoutSecs = Math.max(1, cfg.getTimeoutMs() / 1000);
            temperature = cfg.getTemperature() == null ? 0.2 : cfg.getTemperature().doubleValue();
        } else {
            provider = req.provider() == null ? "openai" : req.provider().trim().toLowerCase(Locale.ROOT);
            baseUrl = resolveBaseUrl(provider, req.baseUrl());
            model = req.model() == null ? "gpt-4o-mini" : req.model().trim();
            apiKey = req.apiKey();

            // Fallback: nếu không có key trong request, và provider KHÔNG phải local,
            // thử lấy key active (để test được "đổi model nhưng giữ key")
            if ((apiKey == null || apiKey.isBlank()) && !LOCAL_NO_KEY_PROVIDERS.contains(provider)) {
                apiKey = resolver
                        .findActive(environmentId)
                        .map(cfg -> safeDecrypt(cfg.getApiKeyEncrypted()))
                        .orElse(null);
            }

            timeoutSecs = req.timeoutMs() == null ? 30 : Math.max(1, req.timeoutMs() / 1000);
            temperature = req.temperature() == null ? 0.2 : req.temperature();
        }

        // Chỉ reject khi provider YÊU CẦU key và không có key
        if (!LOCAL_NO_KEY_PROVIDERS.contains(provider)
                && (apiKey == null || apiKey.isBlank())) {
            return new LlmTestConnectionResponse(false, 0L, "API_KEY_REQUIRED");
        }

        if (baseUrl == null || baseUrl.isBlank()) {
            return new LlmTestConnectionResponse(false, 0L, "BASE_URL_REQUIRED");
        }

        AgentModelPort.ProbeResult result = modelAdapter.probe(
                new AgentModelPort.ProbeRequest(
                        provider, baseUrl, model, apiKey, timeoutSecs, temperature));

        if (result.success()) {
            return new LlmTestConnectionResponse(true, result.latencyMs(), null);
        }

        // NEW — thay thế block ghép chuỗi cũ bằng helper humanizeTestError
        String errMsg = humanizeTestError(provider, baseUrl, model,
                result.errorCode(), result.errorMessage());
        return new LlmTestConnectionResponse(false, result.latencyMs(), errMsg);
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────
    private static String humanizeTestError(
            String provider, String baseUrl, String model,
            String errorCode, String errorMessage) {

        // 1. Dòng đầu: [code] body hoặc (empty body)
        StringBuilder sb = new StringBuilder();
        sb.append('[').append(errorCode != null ? errorCode : "UNKNOWN").append(']');
        if (errorMessage != null && !errorMessage.isBlank()) {
            sb.append(' ').append(sanitizeBody(errorMessage));
        } else {
            sb.append(" (empty body)");
        }

        // 2. Hint theo HTTP status hoặc errorCode đặc biệt
        String hint = resolveHint(provider, baseUrl, model, errorCode);
        if (hint != null) {
            sb.append('\n').append("→ ").append(hint);
        }

        return sb.toString();
    }

    /**
     * Trả hint cụ thể theo status code hoặc provider đặc thù.
     * Trả null nếu không có hint phù hợp.
     */
    private static String resolveHint(
            String provider, String baseUrl, String model, String errorCode) {
        if (errorCode == null)
            return null;

        // Trích status integer từ "HTTP_xxx"
        Integer status = null;
        if (errorCode.startsWith("HTTP_")) {
            try {
                status = Integer.parseInt(errorCode.substring(5));
            } catch (NumberFormatException ignored) {
                // không phải HTTP_xxx → skip
            }
        }

        if (status != null) {
            switch (status) {
                case 400 -> {
                    return "Request không hợp lệ. Kiểm tra lại tên model '"
                            + safe(model) + "' có đúng format của provider không.";
                }
                case 401, 403 -> {
                    return "API key không hợp lệ hoặc đã hết hạn. "
                            + "Cập nhật lại key trong tab LLM Providers → Edit provider → API Key.";
                }
                case 404 -> {
                    return build404Hint(provider, baseUrl, model);
                }
                case 429 -> {
                    return "Đã vượt quota hoặc rate limit của provider. "
                            + "Thử lại sau ít phút hoặc dùng model khác.";
                }
                case 500, 502, 503, 504 -> {
                    return "Provider đang lỗi tạm thời (HTTP " + status + "). "
                            + "Thử lại sau hoặc kiểm tra trạng thái dịch vụ của provider.";
                }
                default -> {
                    return null; // 2xx mà fail? hoặc status lạ → không đoán
                }
            }
        }

        // Không phải HTTP status — là class-level error từ probe
        if (errorCode.startsWith("RESOURCE_ACCESS") || errorCode.contains("Timeout")) {
            return "Không kết nối được tới provider. Kiểm tra lại base URL '"
                    + safe(baseUrl) + "' và kết nối mạng của server.";
        }
        if (errorCode.startsWith("UNKNOWN_HOST") || errorCode.startsWith("SSL")) {
            return "Lỗi DNS/TLS tới base URL '" + safe(baseUrl)
                    + "'. Kiểm tra lại hostname và certificate.";
        }
        return null;
    }

    /** Hint cụ thể cho 404 — provider-aware. */
    private static String build404Hint(String provider, String baseUrl, String model) {
        String p = provider == null ? "" : provider.toLowerCase(Locale.ROOT);

        if (p.contains("gemini") || p.contains("google")) {
            return "Model '" + safe(model) + "' không tồn tại HOẶC base URL sai. "
                    + "Gemini yêu cầu base URL chính xác là "
                    + "https://generativelanguage.googleapis.com/v1beta/openai "
                    + "(KHÔNG có /v1 ở cuối — Spring AI sẽ tự append /chat/completions).";
        }
        if (p.contains("anthropic") || p.contains("claude")) {
            return "Model '" + safe(model) + "' không tồn tại HOẶC base URL sai. "
                    + "Anthropic OpenAI-compat dùng "
                    + "https://api.anthropic.com/v1 (KHÔNG thêm /chat/completions).";
        }
        if (p.contains("deepseek")) {
            return "Model '" + safe(model) + "' không tồn tại. "
                    + "Giá trị hợp lệ: deepseek-chat, deepseek-reasoner. "
                    + "Base URL: https://api.deepseek.com/v1.";
        }
        if (p.contains("openai")) {
            return "Model '" + safe(model) + "' không tồn tại HOẶC base URL sai. "
                    + "Kiểm tra: model name phải là gpt-4o / gpt-4o-mini / "
                    + "gpt-4.1 / o1 / o3-mini...; base URL: https://api.openai.com/v1.";
        }
        // Custom / unknown provider
        return "Model '" + safe(model) + "' không tồn tại HOẶC base URL '"
                + safe(baseUrl) + "' sai. "
                + "Kiểm tra lại cả hai trường với tài liệu của provider.";
    }

    /** Cắt bớt body nếu quá dài, giữ phần đầu — tránh FE render hàng nghìn ký tự. */
    private static String sanitizeBody(String body) {
        if (body == null)
            return "";
        String trimmed = body.trim().replace('\n', ' ').replace('\r', ' ');
        return trimmed.length() > 300
                ? trimmed.substring(0, 300) + "…"
                : trimmed;
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }

    private LlmProviderConfigEntity loadOrThrow(UUID environmentId, UUID id) {
        return repo.findByIdAndEnvironmentIdAndDeletedAtIsNull(id, environmentId)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.VALIDATION_ERROR, "SELF_HEALING_LLM_PROVIDER_NOT_FOUND"));
    }

    private void validateCreate(CreateLlmProviderConfigRequest req) {
        if (req == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_REQUEST_REQUIRED");
        }
        if (req.name() == null || req.name().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_LLM_NAME_REQUIRED");
        }
        if (req.provider() == null || req.provider().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_LLM_PROVIDER_REQUIRED");
        }
        if (req.model() == null || req.model().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_LLM_MODEL_REQUIRED");
        }
    }

    private String resolveBaseUrl(String provider, String provided) {
        return protocolResolver.effectiveBaseUrl(provider, provided);
    }

    private static BigDecimal toBigDecimal(Double v) {
        if (v == null)
            return null;
        double clamped = Math.max(0.0, Math.min(2.0, v));
        return BigDecimal.valueOf(clamped).setScale(2, RoundingMode.HALF_UP);
    }

    private static String derivePrefix(String apiKey) {
        if (apiKey == null || apiKey.length() < 8)
            return "••••";
        int headLen = Math.min(8, apiKey.length() - 4);
        return apiKey.substring(0, headLen) + "..." + apiKey.substring(apiKey.length() - 4);
    }

    private String safeDecrypt(String encrypted) {
        if (encrypted == null || encrypted.isBlank())
            return null;
        try {
            return cipher.decrypt(encrypted);
        } catch (RuntimeException ex) {
            log.warn("llm_api_key_decrypt_failed error={}", ex.getMessage());
            return null;
        }
    }

    private LlmProviderConfigResponse toResponse(LlmProviderConfigEntity e) {
        return new LlmProviderConfigResponse(
                e.getId(),
                e.getName(),
                e.getProvider(),
                e.getBaseUrl(),
                e.getModel(),
                e.getApiKeyPrefix(),
                e.getTimeoutMs(),
                e.getTemperature() == null ? 0.2 : e.getTemperature().doubleValue(),
                e.getMaxTokens(),
                e.isCacheEnabled(),
                e.isEnabled(),
                e.isActive(),
                e.getCreatedAt(),
                e.getUpdatedAt());
    }
}