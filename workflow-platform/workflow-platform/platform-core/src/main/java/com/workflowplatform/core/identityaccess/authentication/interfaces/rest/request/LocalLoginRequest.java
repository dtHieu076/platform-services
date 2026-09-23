package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu HTTP đầu vào của chức năng đăng nhập bằng tài khoản nội bộ.
 *
 * <p>Validation tại lớp REST chỉ kiểm tra cấu trúc request. Chính sách
 * mật khẩu mới không được áp dụng tại đây vì đây là luồng đối soát
 * credential hiện có, không phải luồng tạo hoặc đổi mật khẩu.</p>
 */
public record LocalLoginRequest(

        @NotBlank(message = "Địa chỉ email không được để trống") 
        @Email(message = "Địa chỉ email không đúng định dạng") 
        @Size(max = 254, message = "Địa chỉ email không được vượt quá 254 ký tự") 
        String email,

        @NotBlank(message = "Mật khẩu không được để trống") 
        String password) {
}