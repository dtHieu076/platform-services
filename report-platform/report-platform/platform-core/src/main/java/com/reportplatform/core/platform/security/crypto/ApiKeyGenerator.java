package com.reportplatform.core.platform.security.crypto;

import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

/** Sinh API key ngẫu nhiên an toàn. rawKey chỉ hiện 1 lần, prefix để nhận diện. */
@Component
public class ApiKeyGenerator {
    public record GeneratedKey(String rawKey, String prefix) {}
    private static final SecureRandom RNG = new SecureRandom();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    public GeneratedKey generate() {
        byte[] buf = new byte[32];
        RNG.nextBytes(buf);
        String secret = B64.encodeToString(buf);
        String prefix = "rpk_" + secret.substring(0, 8);
        return new GeneratedKey(prefix + "." + secret, prefix);
    }
}
