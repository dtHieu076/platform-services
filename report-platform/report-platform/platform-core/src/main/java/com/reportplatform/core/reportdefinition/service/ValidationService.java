package com.reportplatform.core.reportdefinition.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.model.AuthenticatedTenant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ValidationService {

    private final ObjectMapper objectMapper;

    /**
     * THIẾT LẬP NÂNG CẤP: Quét Schema và tự động tiêm các tham số hệ thống từ JWT
     * Session vào Params
     */
    public String injectSystemParameters(String paramsJson, String schemaJson, Authentication authentication) {
        try {
            ObjectNode params = (ObjectNode) objectMapper.readTree(paramsJson);
            JsonNode schemaList = objectMapper.readTree(schemaJson);

            if (!schemaList.isArray()) {
                return paramsJson;
            }

            for (JsonNode fieldSchema : schemaList) {
                String name = fieldSchema.get("name").asText();
                String source = fieldSchema.has("source") ? fieldSchema.get("source").asText() : "USER_INPUT";
                String injectedKey = fieldSchema.has("injectedKey") ? fieldSchema.get("injectedKey").asText() : null;

                // Nếu là biến tiêm ngầm, lấy giá trị an toàn từ session để đè vào Params gửi
                // xuống Jasper
                if ("SYSTEM_INJECTED".equalsIgnoreCase(source) && injectedKey != null) {
                    String secureValue = resolveSystemValue(injectedKey, authentication);
                    params.put(name, secureValue);
                }
            }
            return params.toString();
        } catch (Exception e) {
            log.error("Failed to inject secure system parameters", e);
            throw new BusinessException("VAL_010", "System parameters injection failed: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String resolveSystemValue(String key, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null || !(auth.getPrincipal() instanceof AuthenticatedTenant)) {
            return "ANONYMOUS_SESSION";
        }

        AuthenticatedTenant tenantPrincipal = (AuthenticatedTenant) auth.getPrincipal();
        switch (key.toUpperCase()) {
            case "JWT_CLAIM_TENANT_ID":
                return tenantPrincipal.getTenant().getId().toString();
            case "JWT_CLAIM_TENANT_CODE":
                return tenantPrincipal.getTenant().getTenantCode();
            case "JWT_CLAIM_BRANCH_ID":
                // Bóc tách ngầm phân vùng chi nhánh của khách thuê dựa trên tiền tố API Key
                // Prefix
                return "BRANCH_" + tenantPrincipal.getApiKeyPrefix().toUpperCase();
            case "SYSTEM_DATE_NOW":
                return Instant.now().toString();
            default:
                return "UNKNOWN_CLAIM";
        }
    }

    /**
     * Thực thi kiểm duyệt tham số đầu vào (Params) đối chiếu với Schema cấu hình
     */
    public void validate(String paramsJson, String schemaJson) {
        try {
            JsonNode params = objectMapper.readTree(paramsJson);
            JsonNode schemaList = objectMapper.readTree(schemaJson);

            if (!schemaList.isArray()) {
                return;
            }

            for (JsonNode fieldSchema : schemaList) {
                String name = fieldSchema.get("name").asText();
                String expectedType = fieldSchema.get("type").asText();
                boolean required = fieldSchema.has("required") && fieldSchema.get("required").asBoolean();
                String patternStr = (fieldSchema.has("pattern") && !fieldSchema.get("pattern").isNull())
                        ? fieldSchema.get("pattern").asText()
                        : null;
                String source = fieldSchema.has("source") ? fieldSchema.get("source").asText() : "USER_INPUT";

                // Nếu là tham số tiêm ngầm từ hệ thống, bỏ qua việc kiểm duyệt từ phía client
                // truyền lên
                if ("SYSTEM_INJECTED".equalsIgnoreCase(source)) {
                    continue;
                }

                // 1. Kiểm tra thuộc tính bắt buộc (Required constraint) [1]
                if (required && (!params.has(name)
                        || params.get(name).isNull()
                        || (params.get(name).isTextual() && params.get(name).asText().isBlank())
                        || (params.get(name).isContainerNode() && params.get(name).isEmpty()))) {
                    throw new BusinessException(
                            "VAL_001",
                            "Missing required parameter: " + name,
                            HttpStatus.BAD_REQUEST);
                }

                if (params.has(name) && !params.get(name).isNull()) {
                    JsonNode valueNode = params.get(name);

                    // 2. Kiểm duyệt kiểu dữ liệu khớp nối (Data Type Validation) [1]
                    validateType(name, valueNode, expectedType);

                    // 3. Thực thi đối chiếu biểu thức chính quy (Regex Pattern Matching) [1]
                    if (patternStr != null && !patternStr.isBlank()) {
                        try {
                            Pattern pattern = Pattern.compile(patternStr);
                            String valueStr = valueNode.asText();
                            if (!pattern.matcher(valueStr).matches()) {
                                throw new BusinessException(
                                        "VAL_003",
                                        "Parameter '" + name + "' value '" + valueStr
                                                + "' does not match validation pattern: " + patternStr,
                                        HttpStatus.BAD_REQUEST);
                            }
                        } catch (java.util.regex.PatternSyntaxException e) {
                            log.error("Invalid regex pattern configured for parameter {}: {}", name, patternStr);
                        }
                    }
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to execute schema parameters validation", e);
            throw new BusinessException(
                    "VAL_999",
                    "Schema validation engine error: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void validateType(String fieldName, JsonNode value, String expectedType) {
        boolean isTypeMatch = false;
        switch (expectedType.toLowerCase()) {
            case "string":
                isTypeMatch = value.isTextual();
                break;
            case "number":
                isTypeMatch = value.isNumber();
                break;
            case "boolean":
                isTypeMatch = value.isBoolean();
                break;
            case "object":
                isTypeMatch = value.isObject();
                break;
            case "array":
                isTypeMatch = value.isArray();
                break;
            default:
                isTypeMatch = true;
        }

        if (!isTypeMatch) {
            throw new BusinessException(
                    "VAL_002",
                    "Parameter '" + fieldName + "' expects type '" + expectedType + "', but received: "
                            + value.getNodeType().toString(),
                    HttpStatus.BAD_REQUEST);
        }
    }
}