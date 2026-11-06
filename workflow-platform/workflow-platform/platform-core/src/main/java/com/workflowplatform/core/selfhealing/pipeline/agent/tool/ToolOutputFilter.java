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
            String json = com.fasterxml.jackson.databind.json.JsonMapper.builder()
                    .build().writeValueAsString(data);
            if (json.length() <= maxChars)
                return data;
            // Giữ structure nhưng stringify gọn
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("_truncated", true);
            out.put("_originalLength", json.length());
            out.put("_head", json.substring(0, maxChars));
            return out;
        } catch (Exception e) {
            return Map.of("_error", "TRUNCATE_FAILED");
        }
    }

    private Map<String, Object> withEvidenceRef(Map<String, Object> data, String ref) {
        Map<String, Object> out = new LinkedHashMap<>(data);
        out.put("_evidenceRef", ref);
        return out;
    }
}