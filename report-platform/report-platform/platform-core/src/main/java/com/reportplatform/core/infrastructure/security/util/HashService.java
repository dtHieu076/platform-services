package com.reportplatform.core.infrastructure.security.util;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Facade hạ tầng — băm (hash) các giá trị bí mật cần tra cứu trực tiếp qua DB
 * (raw API key -> apiKeyHash), dùng cho cả Provider và Consumer.
 *
 * QUAN TRỌNG: thuật toán PHẢI deterministic (không salt ngẫu nhiên), vì
 * hash() được dùng để build điều kiện WHERE trong các query như
 * ProviderRepository.findByApiKeyHashAndActive(hash) /
 * ConsumerRepository.findByApiKeyHashAndActive(hash) — cùng raw key đưa vào
 * PHẢI luôn cho ra cùng 1 hash để so khớp được bằng "=" ở tầng SQL.
 * Vì lý do này, KHÔNG dùng BCrypt/Argon2 ở đây (các thuật toán đó tự sinh
 * salt ngẫu nhiên mỗi lần hash, không thể dùng cho lookup trực tiếp).
 * API key đã có entropy cao sẵn (xem ApiKeyGenerator) nên SHA-256 thuần là
 * đủ an toàn cho mục đích này — đây không phải nơi băm mật khẩu người dùng
 * (mật khẩu admin vẫn dùng BCrypt qua Spring Security PasswordEncoder, xem
 * AdminUserService).
 */
@Component
public class HashService {

    private static final String ALGORITHM = "SHA-256";

    /**
     * Băm một chuỗi đầu vào (ví dụ raw API key) bằng SHA-256, trả về dạng
     * hex string (lowercase, 64 ký tự).
     */
    public String hash(String rawValue) {
        if (rawValue == null) {
            throw new IllegalArgumentException("rawValue must not be null");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] hashedBytes = digest.digest(rawValue.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashedBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is a mandatory algorithm for every JCA provider (JDK spec) — never
            // happens in practice.
            throw new IllegalStateException("SHA-256 algorithm not available on this JVM", e);
        }
    }
}

/*
 * Quyết định kỹ thuật quan trọng cần bạn nắm rõ:
 * Spec gốc (logic-contracts.txt dòng 51) đề xuất
 * "HashService nên dùng SHA-256 hoặc bcrypt" — nhưng đây thực ra là mâu thuẫn
 * mà tôi đã phát hiện và báo bạn trước khi code:
 * hashService.hash(rawKeyFromHeader) được dùng trực tiếp làm điều kiện WHERE
 * apiKeyHash = :hash trong findByApiKeyHashAndActive() (xem
 * ProviderService.pushData STEP 1). BCrypt sinh salt ngẫu nhiên mỗi lần hash →
 * cùng 1 raw key sẽ ra hash khác nhau mỗi lần → không thể dùng để tra cứu bằng
 * so sánh trực tiếp. Bạn đã chọn đúng — SHA-256 thuần là lựa chọn khả thi duy
 * nhất cho use-case lookup-by-hash này; bcrypt chỉ phù hợp khi verify (như mật
 * khẩu admin trong AdminUserService, nơi không cần tra cứu theo hash).
 * 1 điểm cần bạn lưu ý thêm: KEY_LENGTH = 40 là tôi tự chọn (vượt mức tối thiểu
 * 32 ký tự đề xuất trong spec) để có biên an toàn entropy tốt hơn — nếu bạn
 * muốn đúng khớp 32 ký tự hoặc một con số khác, báo lại để chỉnh.
 */