package com.workflowplatform.core.common.config;

import io.swagger.v3.oas.models.Operation;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

@Configuration
public class OpenApiConfig {

    @Bean
    public OperationCustomizer customGlobalOperationId() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            // 1. Lấy tên lớp Controller (Ví dụ: "TeamController")
            String controllerName = handlerMethod.getBeanType().getSimpleName();

            // Loại bỏ hậu tố "Controller" nếu có để tên gọn hơn (Ví dụ: "Team")
            if (controllerName.endsWith("Controller")) {
                controllerName = controllerName.substring(0, controllerName.length() - "Controller".length());
            }

            // Chuyển chữ cái đầu của Controller thành viết thường (Ví dụ: "team")
            String cleanController = Character.toLowerCase(controllerName.charAt(0)) + controllerName.substring(1);

            // 2. Lấy tên phương thức trong Java (Ví dụ: "list")
            String methodName = handlerMethod.getMethod().getName();

            // Viết hoa chữ cái đầu của tên phương thức (Ví dụ: "List")
            String cleanMethod = Character.toUpperCase(methodName.charAt(0)) + methodName.substring(1);

            // 3. Kết hợp lại để tạo định danh duy nhất (Ví dụ: "teamList")
            operation.setOperationId(cleanController + cleanMethod);
            return operation;
        };
    }
}