package com.workflowplatform.core.identityaccess.authentication.application.command;

import java.util.Locale;
import java.util.Objects;

/**
 * Command bất biến của Use Case đăng nhập nội bộ.
 *
 * <p>Command chuẩn hóa dữ liệu không nhạy cảm tại ranh giới Application
 * Layer. Password được giữ nguyên tuyệt đối để không làm thay đổi
 * credential mà người dùng đã cung cấp.</p>
 */
public record LocalLoginCommand(
        String email,
        String password,
        String ipAddress,
        String userAgent
) {

    private static final int MAX_IP_ADDRESS_LENGTH = 64;
    private static final int MAX_USER_AGENT_LENGTH = 512;

    public LocalLoginCommand {
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(password, "password");

        email = normalizeEmail(email);
        ipAddress = normalizeContextValue(
                ipAddress,
                MAX_IP_ADDRESS_LENGTH
        );
        userAgent = normalizeContextValue(
                userAgent,
                MAX_USER_AGENT_LENGTH
        );
    }

    private static String normalizeEmail(String value) {
        return value
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    private static String normalizeContextValue(
            String value,
            int maximumLength
    ) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }

        String normalized = value.trim();

        if (normalized.length() <= maximumLength) {
            return normalized;
        }

        return normalized.substring(0, maximumLength);
    }

    /**
     * Không trả password trong biểu diễn chuỗi của Command.
     *
     * <p>Record mặc định sinh toString chứa toàn bộ component, bao gồm
     * password dạng rõ. Override này ngăn password bị lộ nếu Command
     * vô tình được đưa vào application log.</p>
     */
    @Override
    public String toString() {
        return "LocalLoginCommand[" +
                "email=" + email +
                ", password=[REDACTED]" +
                ", ipAddress=" + ipAddress +
                ", userAgent=" + userAgent +
                ']';
    }
}