package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter triển khai AuthenticationTokenParserPort, chịu trách nhiệm đọc (parse) 
 * dữ liệu từ JWT Token và tính toán mã Hash SHA-256 cho Token.
 */
public final class JwtAuthenticationTokenParserAdapter implements AuthenticationTokenParserPort {

    private final JwtService jwtService;

    public JwtAuthenticationTokenParserAdapter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Giải mã chuỗi Token thô và trích xuất thành đối tượng ParsedToken chứa các thông tin quan trọng.
     */
    @Override
    public Optional<ParsedToken> parse(String token) {
        // 1. Nếu token null hoặc rỗng thì trả về Optional rỗng
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            String normalizedToken = token.trim();

            // 2. Trích xuất Claims (Payload) và Subject từ JWT
            Map<String, Object> claims = jwtService.parseClaims(normalizedToken);
            String subject = jwtService.subject(normalizedToken);

            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }

            // 3. Chuyển đổi Subject sang kiểu UUID (userId)
            UUID userId = UUID.fromString(subject.trim());

            // 4. Trích xuất và chuyển đổi thời gian hết hạn (exp)
            Instant expiresAt = expiration(claims.get("exp"));
            if (expiresAt == null) {
                return Optional.empty();
            }

            // 5. Trích xuất các thông tin bổ sung: Email và JWT ID (jti)
            String email = nullableText(claims.get("email"));
            String jti = nullableText(claims.get("jti"));

            // 6. Đóng gói thành ParsedToken và trả về
            return Optional.of(new ParsedToken(
                    userId,
                    email,
                    jti,
                    expiresAt
            ));
        } catch (RuntimeException exception) {
            // Nếu token sai cú pháp, bị sửa đổi hoặc hết hạn -> Trả về Optional rỗng an toàn
            return Optional.empty();
        }
    }

    /**
     * Băm chuỗi Token theo thuật toán SHA-256 (dùng để tra cứu trong danh sách token bị thu hồi/Blacklist).
     */
    @Override
    public String hash(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("TOKEN_REQUIRED");
        }

        try {
            // Tạo mã băm SHA-256 cho chuỗi Token
            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(token.trim().getBytes(StandardCharsets.UTF_8));

            // Chuyển đổi mảng byte băm sang dạng chuỗi Hexadecimal (Hex)
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("TOKEN_HASH_FAILED", exception);
        }
    }

    /**
     * Chuyển đổi linh hoạt giá trị của trường "exp" (có thể là Date, Long epoch second, hoặc String) sang Instant.
     */
    private Instant expiration(Object value) {
        if (value instanceof Date date) {
            return date.toInstant();
        }

        if (value instanceof Number number) {
            return Instant.ofEpochSecond(number.longValue());
        }

        if (value instanceof String text && !text.isBlank()) {
            try {
                return Instant.ofEpochSecond(Long.parseLong(text.trim()));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    /**
     * Chuẩn hóa giá trị text: Trả về null nếu giá trị ban đầu null hoặc chuỗi chỉ chứa khoảng trắng.
     */
    private String nullableText(Object value) {
        if (value == null) {
            return null;
        }

        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}