package com.workflowplatform.core.systemconfig.policy;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class SystemConfigPolicy {

  private static final Map<String, Set<String>> WHITELIST = createWhitelist();
  private static final String QUALIFIED_SEPARATOR = ".";

  // ============================================================
  // WHITELIST VALIDATION
  // ============================================================

  /** Kiểm tra key có nằm trong whitelist của group không. Trả về key đầu tiên vi phạm (nếu có). */
  public Optional<String> firstDisallowedKey(String group, Collection<String> keys) {
    Set<String> allowed = WHITELIST.getOrDefault(group, Set.of());
    return keys.stream().filter(key -> !allowed.contains(key)).findFirst();
  }

  /**
   * Lọc các key trong restore config không tương thích (không có trong whitelist). Input là
   * collection "group.key" qualified.
   */
  public List<String> incompatibleRestoreKeys(Collection<String> qualifiedKeys) {
    return qualifiedKeys.stream()
        .map(this::parseQualified)
        .filter(parsed -> parsed.isPresent())
        .map(Optional::get)
        .filter(
            parsed -> {
              Set<String> allowed = WHITELIST.getOrDefault(parsed.group(), Set.of());
              return !allowed.contains(parsed.key());
            })
        .map(parsed -> parsed.group() + QUALIFIED_SEPARATOR + parsed.key())
        .toList();
  }

  // ============================================================
  // CONNECTION TEST
  // ============================================================

  public boolean shouldTestConnection(String group, Boolean requested) {
    return isInfrastructure(group) && (requested == null || requested);
  }

  public boolean isInfrastructure(String group) {
    return "infrastructure".equalsIgnoreCase(group);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Optional<ParsedKey> parseQualified(String raw) {
    if (raw == null || raw.isBlank()) {
      return Optional.empty();
    }
    int sep = raw.indexOf(QUALIFIED_SEPARATOR);
    if (sep <= 0 || sep == raw.length() - 1) {
      return Optional.empty();
    }
    return Optional.of(new ParsedKey(raw.substring(0, sep), raw.substring(sep + 1)));
  }

  private static Map<String, Set<String>> createWhitelist() {
    Map<String, Set<String>> values = new HashMap<>();

    // ── Infrastructure: kết nối hạ tầng (Zeebe gateway, Operate) ──
    values.put(
        "infrastructure",
        keys(
            "zeebe.grpc.address",
            "zeebe.client.security.plaintext",
            "zeebe.client.security.cert_path",
            "operate.rest.base_url"));

    // ── Engine: xác thực & cấu hình engine ──
    values.put(
        "engine",
        keys(
            "zeebe.auth.type",
            "zeebe.oauth.token_url",
            "zeebe.oauth.client_id",
            "zeebe.oauth.client_secret",
            "zeebe.oauth.audience",
            "zeebe.job.default_timeout_ms"));

    // ── Security: chính sách bảo mật tài khoản ──
    values.put(
        "security", keys("token.ttl_minutes", "password.min_length", "account.lockout_attempts"));

    // ── Communication: kênh thông báo ──
    values.put("communication", keys("smtp.host", "smtp.port"));

    // ── Zeebe Export Queue: cấu hình theo % heap ──
    values.put("zeebe-export", keys("queue.heap-allocation-pct", "queue.high-watermark-pct"));

    return Map.copyOf(values);
  }

  private static Set<String> keys(String... keys) {
    return Arrays.stream(keys).collect(Collectors.toUnmodifiableSet());
  }

  private record ParsedKey(String group, String key) {}
}
