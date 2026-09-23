package com.workflowplatform.core.identityaccess.authentication.application.port.out;

/**
 * Port cung cấp các thao tác mật mã đối với credential xác thực.
 */
public interface AuthenticationCredentialPort {

    /**
     * Đối soát mật khẩu dạng rõ với password hash đã lưu.
     */
    boolean matches( String rawPassword, String passwordHash);

    /**
     * Sinh password hash cho các luồng bootstrap hoặc quản lý credential.
     */
    String hash(String rawPassword);

    /**
     * Thực hiện một phép BCrypt match giả khi không có password hash thật.
     *
     * <p>Mục đích là giảm chênh lệch thời gian phản hồi giữa trường hợp
     * email không tồn tại và trường hợp email tồn tại nhưng mật khẩu sai.</p>
     */
    void performDummyMatch(String rawPassword);
}