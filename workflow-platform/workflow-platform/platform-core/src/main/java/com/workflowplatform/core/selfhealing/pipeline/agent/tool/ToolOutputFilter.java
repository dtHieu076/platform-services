package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.selfhealing.domain.entity.SelfHealingEnvironmentConfigEntity;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.regex.Pattern;

/*
Điểm DUY NHẤT redact + truncate kết quả tool trước khi trả LLM.
Dùng ở: ToolRegistry (read output), AgentPromptBuilder (briefing), AgentRunner (báo cáo).
*/

@Component
public class ToolOutputFilter {

    private static final String REDACTED = "[REDACTED]";
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "passwd", "secret", "token", "accesstoken", "refreshtoken",
            "apikey", "authorization", "clientsecret", "credential",
            "ssn", "creditcard", "cardnumber", "cvv");
    private static final List<Pattern> PII_PATTERNS = List.of(
            Pattern.compile("\\b\\d{4}[- ]?\\d{4}[- ]?\\d{4}[- ]?\\d{4}\\b"), // credit card
            Pattern.compile("\\b[\\w.+-]+@[\\w-]+\\.[\\w.-]+\\b"), // email
            Pattern.compile("\\b(0|\\+84)\\d{9,10}\\b") // VN phone
    );
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "(?i)(authorization\\s*[:=]\\s*)(\\S+)|(bearer\\s+)([A-Za-z0-9._\\-]+)|(password\\s*[:=]\\s*)(\"[^\"]*\"|'[^']*'|\\S+)");

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = com.fasterxml.jackson.databind.json.JsonMapper
            .builder().build();

    public record Shaped(Map<String, Object> view, Map<String, Object> full) {
    }

    /**
     * view = thứ model thấy (đã redact + cắt);
     * full = bản đầy đủ đã redact (chỉ khi view bị cắt) để read_evidence đọc lại.
     * Đây là điểm DUY NHẤT quyết định cái gì trả về LLM.
     */
    public Shaped shape(AgentTool.ToolResult result, AgentTool.ToolSpec spec,
            SelfHealingEnvironmentConfigEntity envCfg) {
        if (result == null)
            return new Shaped(Map.of(), null);
        if (result.error() != null)
            return new Shaped(Map.of("error", redactText(result.error())), null);
        Map<String, Object> redacted = redactMap(result.data());
        Map<String, Object> view = truncate(redacted, spec.maxResultChars());
        boolean cut = Boolean.TRUE.equals(view.get("_truncated"));
        if (result.evidenceRef() != null)
            view = withEvidenceRef(view, result.evidenceRef());
        return new Shaped(view, cut ? redacted : null);
    }

    public Map<String, Object> apply(
            AgentTool.ToolResult result, AgentTool.ToolSpec spec,
            SelfHealingEnvironmentConfigEntity envCfg) {
        if (result == null)
            return Map.of();
        Map<String, Object> redacted = redactMap(result.data());
        Map<String, Object> truncated = truncate(redacted, spec.maxResultChars());
        return result.evidenceRef() == null
                ? truncated
                : withEvidenceRef(truncated, result.evidenceRef());
    }

    public Map<String, Object> redactMap(Map<String, Object> data) {
        if (data == null || data.isEmpty())
            return Map.of();
        Map<String, Object> out = new LinkedHashMap<>(data.size());
        data.forEach((k, v) -> out.put(k, redactValue(k, v)));
        return out;
    }

    public String redactText(String text) {
        if (text == null || text.isBlank())
            return text;
        String s = TOKEN_PATTERN.matcher(text).replaceAll(m -> {
            if (m.group(2) != null)
                return m.group(1) + REDACTED;
            if (m.group(4) != null)
                return m.group(3) + REDACTED;
            if (m.group(6) != null)
                return m.group(5) + REDACTED;
            return REDACTED;
        });
        for (Pattern p : PII_PATTERNS)
            s = p.matcher(s).replaceAll(REDACTED);
        return s;
    }

    private Object redactValue(String key, Object value) {
        if (key != null && isSensitive(key))
            return REDACTED;
        if (value instanceof Map<?, ?> m) {
            Map<String, Object> typed = new LinkedHashMap<>();
            m.forEach((k, v) -> typed.put(String.valueOf(k), redactValue(String.valueOf(k), v)));
            return typed;
        }
        if (value instanceof List<?> l) {
            return l.stream().map(x -> redactValue(null, x)).toList();
        }
        if (value instanceof String s)
            return redactText(s);
        return value;
    }

    private boolean isSensitive(String key) {
        String n = key.replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
        return SENSITIVE_KEYS.contains(n);
    }

    /** Truncate xác định: giới hạn số ký tự JSON. Không dùng LLM. */
    private Map<String, Object> truncate(Map<String, Object> data, int maxChars) {
        if (maxChars <= 0)
            return data;
        try {
            String json = JSON.writeValueAsString(data);
            if (json.length() <= maxChars)
                return data;
            // Cắt có cấu trúc: giữ hình dạng JSON thay vì stringify phần đầu (mất shape).
            Map<String, Object> shrunk = new LinkedHashMap<>();
            data.forEach((k, v) -> shrunk.put(k, shrink(v, 0)));
            shrunk.put("_truncated", true);
            shrunk.put("_hint", "read_evidence(ref, field, offset, limit) for the rest");
            if (JSON.writeValueAsString(shrunk).length() <= maxChars)
                return shrunk;
            return Map.of("_truncated", true, "_originalLength", json.length(),
                    "_head", json.substring(0, maxChars));
        } catch (Exception e) {
            return Map.of("_error", "TRUNCATE_FAILED");
        }
    }

    private Object shrink(Object v, int depth) {
        if (v instanceof String s)
            return s.length() > 240 ? s.substring(0, 240) + "…(+" + (s.length() - 240) + ")" : s;
        if (v instanceof List<?> l) {
            int n = Math.min(l.size(), depth == 0 ? 8 : 4);
            List<Object> out = new ArrayList<>();
            for (int i = 0; i < n; i++)
                out.add(shrink(l.get(i), depth + 1));
            if (l.size() > n)
                out.add(Map.of("_more", l.size() - n));
            return out;
        }
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, x) -> out.put(String.valueOf(k), shrink(x, depth + 1)));
            return out;
        }
        return v;
    }

    private Map<String, Object> withEvidenceRef(Map<String, Object> data, String ref) {
        Map<String, Object> out = new LinkedHashMap<>(data);
        out.put("_evidenceRef", ref);
        return out;
    }
}