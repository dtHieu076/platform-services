package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.domain.model.JrxmlChecksum;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Helper thuần — tính SHA-256 của byte content.
 * KHÔNG là port vì SHA-256 có trong JDK, không phụ thuộc framework.
 */
final class ChecksumCalculator {
    private ChecksumCalculator() {}

    static JrxmlChecksum sha256Of(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content);
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return JrxmlChecksum.of(sb.toString());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
