# setup.ps1
# Report Platform Skeleton Code Generator
# Generates all Java classes for Spring Boot 3.2 application

Write-Host "Starting Report Platform skeleton code generation..." -ForegroundColor Green

# ============================================
# 1. COMMON / BASE CLASSES
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\base"
New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\exception"
New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\response"

# BaseEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\base\BaseEntity.java" -Value @"
package com.reportplatform.core.common.base;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
"@

# BusinessException.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\exception\BusinessException.java" -Value @"
package com.reportplatform.core.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus httpStatus;
    private final Object details;

    public BusinessException(String errorCode, String message, HttpStatus httpStatus) {
        this(errorCode, message, httpStatus, null);
    }

    public BusinessException(String errorCode, String message, HttpStatus httpStatus, Object details) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.details = details;
    }
}
"@

# GlobalExceptionHandler.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\exception\GlobalExceptionHandler.java" -Value @"
package com.reportplatform.core.common.exception;

import com.reportplatform.core.common.response.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex) {
        ErrorResponse response = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .details(ex.getDetails())
                .build();
        return ResponseEntity.status(ex.getHttpStatus()).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );
        ErrorResponse response = ErrorResponse.builder()
                .errorCode("VALIDATION_FAILED")
                .message("Validation failed")
                .details(errors)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}
"@

# ErrorResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\response\ErrorResponse.java" -Value @"
package com.reportplatform.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    private String errorCode;
    private String message;
    private Object details;
}
"@

# ApiResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\response\ApiResponse.java" -Value @"
package com.reportplatform.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    private boolean success;
    private T data;
    private ErrorResponse error;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> error(String errorCode, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorResponse.builder()
                        .errorCode(errorCode)
                        .message(message)
                        .build())
                .build();
    }
}
"@

# PageResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\common\response\PageResponse.java" -Value @"
package com.reportplatform.core.common.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> items;
    private int page;
    private int pageSize;
    private long totalItems;
}
"@

# ============================================
# 2. FEATURE: tenant
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\dto"

# TenantEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\TenantEntity.java" -Value @"
package com.reportplatform.core.tenant;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "tenant")
public class TenantEntity extends BaseEntity {

    @Column(name = "tenant_code", length = 64, nullable = false, unique = true)
    private String tenantCode;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private TenantStatus status;

    public enum TenantStatus {
        ACTIVE, SUSPENDED, DEACTIVATED
    }
}
"@

# TenantRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\TenantRepository.java" -Value @"
package com.reportplatform.core.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantRepository extends JpaRepository<TenantEntity, UUID> {

    boolean existsByTenantCode(String tenantCode);

    Optional<TenantEntity> findByTenantCode(String tenantCode);

    @Query("SELECT t FROM TenantEntity t WHERE t.id = :id AND t.status = 'ACTIVE'")
    Optional<TenantEntity> findActiveById(@Param("id") UUID id);
}
"@

# CreateTenantRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\dto\CreateTenantRequest.java" -Value @"
package com.reportplatform.core.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTenantRequest {

    @NotBlank(message = "tenantCode is required")
    @Size(max = 64, message = "tenantCode must not exceed 64 characters")
    private String tenantCode;

    @NotBlank(message = "name is required")
    @Size(max = 255, message = "name must not exceed 255 characters")
    private String name;

    @Size(max = 1000, message = "description must not exceed 1000 characters")
    private String description;
}
"@

# UpdateTenantStatusRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\dto\UpdateTenantStatusRequest.java" -Value @"
package com.reportplatform.core.tenant.dto;

import com.reportplatform.core.tenant.TenantEntity;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTenantStatusRequest {

    @NotNull(message = "status is required")
    private TenantEntity.TenantStatus status;

    private String reason;
}
"@

# TenantResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\dto\TenantResponse.java" -Value @"
package com.reportplatform.core.tenant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.tenant.TenantEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TenantResponse {
    private UUID id;
    private String tenantCode;
    private String name;
    private String description;
    private TenantEntity.TenantStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
"@

# TenantController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\TenantController.java" -Value @"
package com.reportplatform.core.tenant;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
            @Valid @RequestBody CreateTenantRequest request) {
        TenantResponse response = tenantService.createTenant(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TenantResponse>> updateTenantStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantStatusRequest request) {
        TenantResponse response = tenantService.updateTenantStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# TenantService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\tenant\TenantService.java" -Value @"
package com.reportplatform.core.tenant;

import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    // private final ReportDefinitionRepository reportDefinitionRepository;
    // private final ReportJobRepository reportJobRepository;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - tenantCode must be unique
     *
     * STEP 1: Check if tenant code already exists -> throw 409 TENANT_CODE_EXISTS
     * STEP 2: Create new tenant entity with ACTIVE status
     * STEP 3: Save tenant to database
     * STEP 4: Record audit log action "TENANT_CREATED"
     *
     * POST-CONDITIONS:
     * - Tenant is created with ACTIVE status
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - TENANT_001: Tenant code already exists (409 CONFLICT)
     */
    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Tenant exists with given ID
     *
     * STEP 1: Find tenant by ID -> throw 404 TENANT_NOT_FOUND if not exists
     * STEP 2: If status is DEACTIVATED, check for active resources (jobs, definitions)
     * STEP 3: Update tenant status
     * STEP 4: Record audit log "TENANT_STATUS_CHANGED" with reason
     *
     * POST-CONDITIONS:
     * - Tenant status is updated
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - TENANT_002: Tenant not found (404 NOT_FOUND)
     * - TENANT_003: Tenant has active resources, cannot deactivate (409 CONFLICT)
     */
    @Transactional
    public TenantResponse updateTenantStatus(UUID tenantId, UpdateTenantStatusRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 3. FEATURE: provider
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto"

# ProviderRegistrationEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\ProviderRegistrationEntity.java" -Value @"
package com.reportplatform.core.provider;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "provider_registration")
public class ProviderRegistrationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "callback_url", length = 512, nullable = false)
    private String callbackUrl;

    @Column(name = "api_key_hash", length = 255, nullable = false)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", length = 12, nullable = false)
    private String apiKeyPrefix;

    @Column(name = "max_attempts")
    private Integer maxAttempts;

    @Column(name = "initial_backoff_ms")
    private Integer initialBackoffMs;

    @Column(name = "backoff_multiplier", precision = 3, scale = 1)
    private BigDecimal backoffMultiplier;

    @Column(name = "timeout_ms")
    private Integer timeoutMs;

    @Column(name = "pull_rate_limit_per_min", nullable = false)
    private Integer pullRateLimitPerMin;

    @Column(name = "max_payload_bytes", nullable = false)
    private Long maxPayloadBytes;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ProviderStatus status;

    public enum ProviderStatus {
        ACTIVE, REVOKED
    }
}
"@

# ProviderRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\ProviderRepository.java" -Value @"
package com.reportplatform.core.provider;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProviderRepository extends JpaRepository<ProviderRegistrationEntity, UUID> {

    @Query("SELECT p FROM ProviderRegistrationEntity p WHERE p.apiKeyHash = :hash AND p.status = 'ACTIVE'")
    Optional<ProviderRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT p FROM ProviderRegistrationEntity p WHERE p.tenant.id = :tenantId AND p.status = 'ACTIVE'")
    Optional<ProviderRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    boolean existsByTenantIdAndStatus(UUID tenantId, ProviderRegistrationEntity.ProviderStatus status);
}
"@

# RegisterProviderRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto\RegisterProviderRequest.java" -Value @"
package com.reportplatform.core.provider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterProviderRequest {

    @NotNull(message = "tenantId is required")
    private java.util.UUID tenantId;

    @NotBlank(message = "callbackUrl is required")
    @URL(message = "callbackUrl must be a valid URL")
    @Size(max = 512, message = "callbackUrl must not exceed 512 characters")
    private String callbackUrl;

    @Positive(message = "maxAttempts must be positive")
    private Integer maxAttempts;

    @Positive(message = "initialBackoffMs must be positive")
    private Integer initialBackoffMs;

    @Positive(message = "backoffMultiplier must be positive")
    private BigDecimal backoffMultiplier;

    @Positive(message = "timeoutMs must be positive")
    private Integer timeoutMs;

    @Positive(message = "pullRateLimitPerMin must be positive")
    @Builder.Default
    private Integer pullRateLimitPerMin = 60;

    @Positive(message = "maxPayloadBytes must be positive")
    @Builder.Default
    private Long maxPayloadBytes = 5242880L;
}
"@

# ProviderRegistrationResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto\ProviderRegistrationResponse.java" -Value @"
package com.reportplatform.core.provider.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProviderRegistrationResponse {
    private UUID id;
    private UUID tenantId;
    private String callbackUrl;
    private String apiKey;
    private String apiKeyPrefix;
    private ProviderRegistrationEntity.ProviderStatus status;
    private Instant createdAt;
}
"@

# ApiKeyIssuedResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto\ApiKeyIssuedResponse.java" -Value @"
package com.reportplatform.core.provider.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiKeyIssuedResponse {
    private String apiKey;
    private String apiKeyPrefix;
}
"@

# PushDataRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto\PushDataRequest.java" -Value @"
package com.reportplatform.core.provider.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDataRequest {

    @NotBlank(message = "correlationId is required")
    private String correlationId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    @NotNull(message = "data is required")
    private JsonNode data;
}
"@

# PushDataResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\dto\PushDataResponse.java" -Value @"
package com.reportplatform.core.provider.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDataResponse {
    private String correlationId;
    private String status;
    private Instant expiresAt;
}
"@

# ProviderAdminController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\ProviderAdminController.java" -Value @"
package com.reportplatform.core.provider;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/providers")
@RequiredArgsConstructor
public class ProviderAdminController {

    private final ProviderService providerService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProviderRegistrationResponse>> registerProvider(
            @Valid @RequestBody RegisterProviderRequest request) {
        ProviderRegistrationResponse response = providerService.registerProvider(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/regenerate-key")
    public ResponseEntity<ApiResponse<ApiKeyIssuedResponse>> regenerateKey(
            @PathVariable UUID id) {
        ApiKeyIssuedResponse response = providerService.regenerateKey(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# ProviderDataController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\ProviderDataController.java" -Value @"
package com.reportplatform.core.provider;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.provider.dto.PushDataRequest;
import com.reportplatform.core.provider.dto.PushDataResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/data")
@RequiredArgsConstructor
public class ProviderDataController {

    private final ProviderService providerService;

    @PostMapping
    public ResponseEntity<ApiResponse<PushDataResponse>> pushData(
            @Valid @RequestBody PushDataRequest request) {
        PushDataResponse response = providerService.pushData(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(response));
    }
}
"@

# ProviderService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\provider\ProviderService.java" -Value @"
package com.reportplatform.core.provider;

import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.PushDataRequest;
import com.reportplatform.core.provider.dto.PushDataResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderRepository providerRepository;
    private final TenantRepository tenantRepository;
    private final IncomingDataRepository incomingDataRepository;
    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportJobRepository reportJobRepository;
    // private final AuditLogService auditLogService;
    // private final HashService hashService;
    // private final ApiKeyGenerator apiKeyGenerator;
    // private final ValidationService validationService;
    // private final QuotaService quotaService;
    // private final DataResolutionService dataResolutionService;
    // private final AsyncJobDispatcher asyncJobDispatcher;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists with given tenantId
     * - callbackUrl must be valid URL format
     *
     * STEP 1: Find tenant by ID -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Validate callbackUrl format -> throw 400 INVALID_CALLBACK_URL
     * STEP 3: Generate raw API key and hash it
     * STEP 4: Save provider registration with ACTIVE status
     * STEP 5: Record audit log "PROVIDER_REGISTERED"
     *
     * POST-CONDITIONS:
     * - Provider is registered with ACTIVE status
     * - Raw API key is returned (shown once only)
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - PROV_001: Tenant not found (404 NOT_FOUND)
     * - PROV_002: Invalid callback URL format (400 INVALID_INPUT)
     */
    @Transactional
    public ProviderRegistrationResponse registerProvider(RegisterProviderRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Provider exists with given ID
     *
     * STEP 1: Find provider by ID -> throw 404 NOT_FOUND
     * STEP 2: Generate new raw API key
     * STEP 3: Update hash and prefix
     * STEP 4: Record audit log "PROVIDER_KEY_REGENERATED"
     *
     * POST-CONDITIONS:
     * - Old API key is invalidated immediately
     * - New raw API key is returned
     *
     * EXCEPTIONS:
     * - PROV_003: Provider not found (404 NOT_FOUND)
     */
    @Transactional
    public ApiKeyIssuedResponse regenerateKey(UUID providerId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Provider API key is valid and active
     * - Tenant status is ACTIVE
     * - correlationId is unique
     * - Data schema matches report definition
     * - Payload size within limit
     *
     * STEP 1: Resolve provider from API key -> throw 401 UNAUTHORIZED
     * STEP 2: Check provider status ACTIVE -> throw 401
     * STEP 3: Check quota (PUSH_PER_MIN) -> throw 429 RATE_LIMIT_EXCEEDED
     * STEP 4: Find report definition by reportCode -> throw 400 UNKNOWN_REPORT
     * STEP 5: Validate payload size -> throw 413 PAYLOAD_TOO_LARGE
     * STEP 6: Validate data against schema -> throw 400 SCHEMA_VALIDATION_FAILED
     * STEP 7: Check correlationId conflict -> throw 409 CORRELATION_ID_CONFLICT
     * STEP 8: Save incoming_data with TTL 1 hour
     * STEP 9: If job waiting for this correlationId, mark resolved and resume
     *
     * POST-CONDITIONS:
     * - Data is stored in incoming_data with TTL
     * - Waiting job is resumed if exists
     *
     * EXCEPTIONS:
     * - PROV_004: Invalid API key (401 UNAUTHORIZED)
     * - PROV_005: Rate limit exceeded (429 RATE_LIMIT_EXCEEDED)
     * - PROV_006: Unknown reportCode (400 INVALID_INPUT)
     * - PROV_007: Payload too large (413 PAYLOAD_TOO_LARGE)
     * - PROV_008: Schema validation failed (400 SCHEMA_VALIDATION_FAILED)
     * - PROV_009: Correlation ID conflict (409 CORRELATION_ID_CONFLICT)
     */
    @Transactional
    public PushDataResponse pushData(PushDataRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 4. FEATURE: consumer
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\dto"

# ConsumerRegistrationEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerRegistrationEntity.java" -Value @"
package com.reportplatform.core.consumer;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "consumer_registration")
public class ConsumerRegistrationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "api_key_hash", length = 255, nullable = false)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", length = 12, nullable = false)
    private String apiKeyPrefix;

    @Column(name = "request_rate_limit_per_min", nullable = false)
    private Integer requestRateLimitPerMin;

    @Column(name = "max_concurrent_jobs", nullable = false)
    private Integer maxConcurrentJobs;

    @Column(name = "max_jobs_per_day", nullable = false)
    private Integer maxJobsPerDay;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ConsumerStatus status;

    public enum ConsumerStatus {
        ACTIVE, REVOKED
    }
}
"@

# ConsumerRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerRepository.java" -Value @"
package com.reportplatform.core.consumer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConsumerRepository extends JpaRepository<ConsumerRegistrationEntity, UUID> {

    @Query("SELECT c FROM ConsumerRegistrationEntity c WHERE c.apiKeyHash = :hash AND c.status = 'ACTIVE'")
    Optional<ConsumerRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT c FROM ConsumerRegistrationEntity c WHERE c.tenant.id = :tenantId AND c.status = 'ACTIVE'")
    Optional<ConsumerRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);
}
"@

# RegisterConsumerRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\dto\RegisterConsumerRequest.java" -Value @"
package com.reportplatform.core.consumer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterConsumerRequest {

    @NotNull(message = "tenantId is required")
    private java.util.UUID tenantId;

    @Positive(message = "requestRateLimitPerMin must be positive")
    @Builder.Default
    private Integer requestRateLimitPerMin = 120;

    @Positive(message = "maxConcurrentJobs must be positive")
    @Builder.Default
    private Integer maxConcurrentJobs = 20;

    @Positive(message = "maxJobsPerDay must be positive")
    @Builder.Default
    private Integer maxJobsPerDay = 5000;
}
"@

# ConsumerRegistrationResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\dto\ConsumerRegistrationResponse.java" -Value @"
package com.reportplatform.core.consumer.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.consumer.ConsumerRegistrationEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConsumerRegistrationResponse {
    private UUID id;
    private UUID tenantId;
    private String apiKey;
    private String apiKeyPrefix;
    private ConsumerRegistrationEntity.ConsumerStatus status;
    private Instant createdAt;
}
"@

# ConsumerAdminController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerAdminController.java" -Value @"
package com.reportplatform.core.consumer;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/consumers")
@RequiredArgsConstructor
public class ConsumerAdminController {

    private final ConsumerService consumerService;

    @PostMapping
    public ResponseEntity<ApiResponse<ConsumerRegistrationResponse>> registerConsumer(
            @Valid @RequestBody RegisterConsumerRequest request) {
        ConsumerRegistrationResponse response = consumerService.registerConsumer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/regenerate-key")
    public ResponseEntity<ApiResponse<ApiKeyIssuedResponse>> regenerateKey(
            @PathVariable UUID id) {
        ApiKeyIssuedResponse response = consumerService.regenerateKey(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# ConsumerService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\consumer\ConsumerService.java" -Value @"
package com.reportplatform.core.consumer;

import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsumerService {

    private final ConsumerRepository consumerRepository;
    private final TenantRepository tenantRepository;
    // private final AuditLogService auditLogService;
    // private final HashService hashService;
    // private final ApiKeyGenerator apiKeyGenerator;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists with given tenantId
     *
     * STEP 1: Find tenant by ID -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Generate raw API key and hash it
     * STEP 3: Save consumer registration with ACTIVE status
     * STEP 4: Record audit log "CONSUMER_REGISTERED"
     *
     * POST-CONDITIONS:
     * - Consumer is registered with ACTIVE status
     * - Raw API key is returned (shown once only)
     *
     * EXCEPTIONS:
     * - CONS_001: Tenant not found (404 NOT_FOUND)
     */
    @Transactional
    public ConsumerRegistrationResponse registerConsumer(RegisterConsumerRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Consumer exists with given ID
     *
     * STEP 1: Find consumer by ID -> throw 404 NOT_FOUND
     * STEP 2: Generate new raw API key
     * STEP 3: Update hash and prefix
     * STEP 4: Record audit log "CONSUMER_KEY_REGENERATED"
     *
     * POST-CONDITIONS:
     * - Old API key is invalidated immediately
     * - New raw API key is returned
     *
     * EXCEPTIONS:
     * - CONS_002: Consumer not found (404 NOT_FOUND)
     */
    @Transactional
    public ApiKeyIssuedResponse regenerateKey(UUID consumerId) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 5. FEATURE: template
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\dto"

# ReportTemplateEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\ReportTemplateEntity.java" -Value @"
package com.reportplatform.core.template;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_template")
public class ReportTemplateEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "file_storage_key", length = 512, nullable = false)
    private String fileStorageKey;

    @Column(name = "jrxml_checksum", length = 64, nullable = false)
    private String jrxmlChecksum;

    @Column(name = "compiled_cache_key", length = 512)
    private String compiledCacheKey;

    @Column(name = "output_formats_supported", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String[] outputFormatsSupported;
}
"@

# TemplateRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\TemplateRepository.java" -Value @"
package com.reportplatform.core.template;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TemplateRepository extends JpaRepository<ReportTemplateEntity, UUID> {
}
"@

# TemplateResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\dto\TemplateResponse.java" -Value @"
package com.reportplatform.core.template.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TemplateResponse {
    private UUID id;
    private UUID tenantId;
    private String jrxmlChecksum;
    private String[] outputFormatsSupported;
    private Instant createdAt;
}
"@

# TestRenderRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\dto\TestRenderRequest.java" -Value @"
package com.reportplatform.core.template.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestRenderRequest {

    @NotNull(message = "sampleData is required")
    private JsonNode sampleData;

    private String outputFormat;
}
"@

# TestRenderResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\dto\TestRenderResponse.java" -Value @"
package com.reportplatform.core.template.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestRenderResponse {
    private String previewUrl;
    private Instant expiresAt;
}
"@

# TemplateController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\TemplateController.java" -Value @"
package com.reportplatform.core.template;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    public ResponseEntity<ApiResponse<TemplateResponse>> uploadTemplate(
            @RequestParam("tenantId") UUID tenantId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "outputFormatsSupported", required = false) String[] outputFormatsSupported) {
        TemplateResponse response = templateService.uploadTemplate(tenantId, file, outputFormatsSupported);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/test-render")
    public ResponseEntity<ApiResponse<TestRenderResponse>> testRender(
            @PathVariable UUID id,
            @Valid @RequestBody TestRenderRequest request) {
        TestRenderResponse response = templateService.testRender(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# TemplateService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\template\TemplateService.java" -Value @"
package com.reportplatform.core.template;

import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TenantRepository tenantRepository;
    // private final AuditLogService auditLogService;
    // private final StorageService storageService;
    // private final JasperCompileService jasperCompileService;
    // private final JasperFillService jasperFillService;
    // private final JasperExportService jasperExportService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists
     * - File is well-formed XML
     * - File size within limit
     *
     * STEP 1: Find tenant -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Validate file is well-formed XML -> throw 400 INVALID_XML
     * STEP 3: Calculate SHA-256 checksum
     * STEP 4: Upload file to object storage
     * STEP 5: Save template entity
     * STEP 6: Record audit log "TEMPLATE_UPLOADED"
     *
     * POST-CONDITIONS:
     * - Template is saved with storage reference
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - TEMPL_001: Tenant not found (404 NOT_FOUND)
     * - TEMPL_002: Invalid XML file (400 INVALID_XML)
     * - TEMPL_003: File too large (413 FILE_TOO_LARGE)
     */
    @Transactional
    public TemplateResponse uploadTemplate(UUID tenantId, MultipartFile file, String[] outputFormatsSupported) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Template exists
     * - Template compiles successfully
     * - Sample data is valid for render
     *
     * STEP 1: Find template -> throw 404 NOT_FOUND
     * STEP 2: Compile template -> catch COMPILE_FAILED with line/column details
     * STEP 3: Fill report with sample data -> catch RENDER_FAILED
     * STEP 4: Export to requested format (default PDF)
     * STEP 5: Upload temporary file with 15min TTL
     * STEP 6: Generate presigned URL for preview
     *
     * POST-CONDITIONS:
     * - Preview file is uploaded with 15min TTL
     * - Presigned URL is returned
     *
     * EXCEPTIONS:
     * - TEMPL_004: Template not found (404 NOT_FOUND)
     * - TEMPL_005: Compile failed (422 COMPILE_FAILED)
     * - TEMPL_006: Render failed (422 RENDER_FAILED)
     */
    public TestRenderResponse testRender(UUID templateId, TestRenderRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 6. FEATURE: reportdefinition
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto"

# ReportDefinitionEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionEntity.java" -Value @"
package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_definition")
public class ReportDefinitionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "current_active_version_id")
    private java.util.UUID currentActiveVersionId;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportDefinitionStatus status;

    public enum ReportDefinitionStatus {
        ACTIVE, INACTIVE
    }
}
"@

# ReportDefinitionVersionEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionVersionEntity.java" -Value @"
package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import com.reportplatform.core.template.ReportTemplateEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_definition_version")
public class ReportDefinitionVersionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_definition_id", nullable = false)
    private ReportDefinitionEntity reportDefinition;

    @Column(name = "version_number", length = 16, nullable = false)
    private String versionNumber;

    @Column(name = "schema_json", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String schemaJson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private ReportTemplateEntity template;

    @Column(name = "channel_default", length = 8)
    @Enumerated(EnumType.STRING)
    private ChannelDefault channelDefault;

    @Column(name = "template_complexity", length = 8, nullable = false)
    @Enumerated(EnumType.STRING)
    private TemplateComplexity templateComplexity;

    @Column(name = "sub_report_count", nullable = false)
    private Integer subReportCount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_registration_id")
    private ProviderRegistrationEntity providerRegistration;

    @Column(name = "default_output_format", length = 8, nullable = false)
    private String defaultOutputFormat;

    @Column(name = "result_ttl_seconds")
    private Integer resultTtlSeconds;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private VersionStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    public enum ChannelDefault {
        SYNC, ASYNC
    }

    public enum TemplateComplexity {
        LOW, MEDIUM, HIGH
    }

    public enum VersionStatus {
        DRAFT, ACTIVE, DEPRECATED
    }
}
"@

# ReportDefinitionRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionRepository.java" -Value @"
package com.reportplatform.core.reportdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportDefinitionRepository extends JpaRepository<ReportDefinitionEntity, UUID> {

    @Query("SELECT rd FROM ReportDefinitionEntity rd WHERE rd.tenant.id = :tenantId AND rd.reportCode = :reportCode")
    Optional<ReportDefinitionEntity> findByTenantAndCode(@Param("tenantId") UUID tenantId, @Param("reportCode") String reportCode);

    boolean existsByTenantIdAndReportCode(UUID tenantId, String reportCode);

    @Query("SELECT CASE WHEN COUNT(rd) > 0 THEN true ELSE false END FROM ReportDefinitionEntity rd WHERE rd.tenant.id = :tenantId AND rd.status = 'ACTIVE'")
    boolean existsActiveByTenant(@Param("tenantId") UUID tenantId);
}
"@

# ReportDefinitionVersionRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionVersionRepository.java" -Value @"
package com.reportplatform.core.reportdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportDefinitionVersionRepository extends JpaRepository<ReportDefinitionVersionEntity, UUID> {

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.status = 'ACTIVE'")
    Optional<ReportDefinitionVersionEntity> findActiveByDefinitionId(@Param("defId") UUID defId);

    @Query("SELECT v FROM ReportDefinitionVersionEntity v WHERE v.reportDefinition.id = :defId AND v.versionNumber = :version")
    Optional<ReportDefinitionVersionEntity> findByDefinitionAndVersion(@Param("defId") UUID defId, @Param("version") String version);

    boolean existsByReportDefinitionIdAndVersionNumber(UUID defId, String versionNumber);
}
"@

# CreateReportDefinitionRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\CreateReportDefinitionRequest.java" -Value @"
package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReportDefinitionRequest {

    @NotNull(message = "tenantId is required")
    private UUID tenantId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    @NotNull(message = "templateId is required")
    private UUID templateId;

    @NotNull(message = "schema is required")
    private JsonNode schema;

    private ReportDefinitionVersionEntity.ChannelDefault channelDefault;

    @Builder.Default
    private ReportDefinitionVersionEntity.TemplateComplexity templateComplexity = ReportDefinitionVersionEntity.TemplateComplexity.MEDIUM;

    @Builder.Default
    private Integer subReportCount = 0;

    private UUID providerRegistrationId;

    @Builder.Default
    private String defaultOutputFormat = "PDF";

    private Integer resultTtlSeconds;
}
"@

# ReportDefinitionResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\ReportDefinitionResponse.java" -Value @"
package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.ReportDefinitionEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportDefinitionResponse {
    private UUID id;
    private UUID tenantId;
    private String reportCode;
    private ReportDefinitionEntity.ReportDefinitionStatus status;
    private ReportDefinitionVersionResponse firstVersion;
    private Instant createdAt;
}
"@

# ReportDefinitionVersionResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\ReportDefinitionVersionResponse.java" -Value @"
package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportDefinitionVersionResponse {
    private UUID id;
    private String versionNumber;
    private JsonNode schemaJson;
    private UUID templateId;
    private ReportDefinitionVersionEntity.ChannelDefault channelDefault;
    private ReportDefinitionVersionEntity.TemplateComplexity templateComplexity;
    private Integer subReportCount;
    private UUID providerRegistrationId;
    private String defaultOutputFormat;
    private Integer resultTtlSeconds;
    private ReportDefinitionVersionEntity.VersionStatus status;
    private Instant publishedAt;
    private UUID previousVersionId;
}
"@

# PublishVersionResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\dto\PublishVersionResponse.java" -Value @"
package com.reportplatform.core.reportdefinition.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PublishVersionResponse {
    private ReportDefinitionVersionEntity.VersionStatus status;
    private UUID previousVersionId;
}
"@

# ReportDefinitionController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionController.java" -Value @"
package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/report-definitions")
@RequiredArgsConstructor
public class ReportDefinitionController {

    private final ReportDefinitionService reportDefinitionService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReportDefinitionResponse>> createReportDefinition(
            @Valid @RequestBody CreateReportDefinitionRequest request) {
        ReportDefinitionResponse response = reportDefinitionService.createReportDefinition(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/versions/{versionId}/publish")
    public ResponseEntity<ApiResponse<PublishVersionResponse>> publishVersion(
            @PathVariable UUID id,
            @PathVariable UUID versionId) {
        PublishVersionResponse response = reportDefinitionService.publishVersion(id, versionId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# VersioningRuleService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\VersioningRuleService.java" -Value @"
package com.reportplatform.core.reportdefinition;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VersioningRuleService {

    // private final ReportDefinitionVersionRepository versionRepository;

    /**
     * PRE-CONDITIONS:
     * - Previous version schema exists (may be null for first version)
     * - New schema is provided
     * - Version number is provided
     *
     * STEP 1: If no previous version, skip validation
     * STEP 2: Compare schema changes (field addition/removal/type change)
     * STEP 3: Validate version bump matches semantic rules
     *   - MAJOR: Breaking changes (field type change, required field removal)
     *   - MINOR: Non-breaking additions (optional field addition)
     * STEP 4: Throw if version bump doesn't match change type
     *
     * POST-CONDITIONS:
     * - Version number is validated against schema changes
     *
     * EXCEPTIONS:
     * - VERS_001: Version bump mismatch (400 MISMATCHED_VERSION_BUMP)
     */
    public void validateBump(ReportDefinitionVersionEntity previousVersion,
                              String newSchemaJson,
                              String newVersionNumber) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ReportDefinitionService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\reportdefinition\ReportDefinitionService.java" -Value @"
package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportDefinitionService {

    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportDefinitionVersionRepository versionRepository;
    private final TemplateRepository templateRepository;
    private final ProviderRepository providerRepository;
    private final TenantRepository tenantRepository;
    private final VersioningRuleService versioningRuleService;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Tenant exists
     * - reportCode is unique within tenant
     * - Template exists
     * - Provider exists (if provided)
     *
     * STEP 1: Check tenant exists -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Check reportCode uniqueness -> throw 409 REPORT_CODE_EXISTS
     * STEP 3: Find template -> throw 404 TEMPLATE_NOT_FOUND
     * STEP 4: Create ReportDefinition with ACTIVE status
     * STEP 5: Create first version with "1.0" and DRAFT status
     * STEP 6: Record audit log "REPORT_DEFINITION_CREATED"
     *
     * POST-CONDITIONS:
     * - ReportDefinition created with ACTIVE status
     * - First version created with DRAFT status
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - DEF_001: Tenant not found (404 NOT_FOUND)
     * - DEF_002: Report code already exists (409 REPORT_CODE_EXISTS)
     * - DEF_003: Template not found (404 NOT_FOUND)
     */
    @Transactional
    public ReportDefinitionResponse createReportDefinition(CreateReportDefinitionRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - ReportDefinition exists
     * - Version exists and is in DRAFT status
     * - Version number follows semantic versioning rules
     *
     * STEP 1: Find version -> throw 404 NOT_FOUND
     * STEP 2: Verify version belongs to definition -> throw 404
     * STEP 3: Check version is DRAFT -> throw 409 VERSION_NOT_DRAFT
     * STEP 4: Find previous active version
     * STEP 5: Validate version bump via VersioningRuleService
     * STEP 6: Deprecate previous active version
     * STEP 7: Activate new version
     * STEP 8: Update definition's currentActiveVersionId
     * STEP 9: Record audit log "REPORT_VERSION_PUBLISHED"
     *
     * POST-CONDITIONS:
     * - Previous active version is DEPRECATED
     * - New version is ACTIVE
     * - Definition points to new version
     *
     * EXCEPTIONS:
     * - DEF_004: Version not found (404 NOT_FOUND)
     * - DEF_005: Version is not DRAFT (409 VERSION_NOT_DRAFT)
     * - DEF_006: Version bump mismatch (400 MISMATCHED_VERSION_BUMP)
     */
    @Transactional
    public PublishVersionResponse publishVersion(UUID reportDefId, UUID versionId) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 7. FEATURE: sharepermission
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\dto"

# ReportSharePermissionEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\ReportSharePermissionEntity.java" -Value @"
package com.reportplatform.core.sharepermission;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_share_permission")
public class ReportSharePermissionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_tenant_id", nullable = false)
    private TenantEntity ownerTenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_tenant_id", nullable = false)
    private TenantEntity targetTenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_by")
    private java.util.UUID createdBy;
}
"@

# SharePermissionRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionRepository.java" -Value @"
package com.reportplatform.core.sharepermission;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SharePermissionRepository extends JpaRepository<ReportSharePermissionEntity, UUID> {

    @Query("SELECT sp FROM ReportSharePermissionEntity sp WHERE sp.ownerTenant.id = :ownerId AND sp.targetTenant.id = :targetId AND sp.reportCode = :reportCode")
    Optional<ReportSharePermissionEntity> findByOwnerTargetAndReportCode(
            @Param("ownerId") UUID ownerId,
            @Param("targetId") UUID targetId,
            @Param("reportCode") String reportCode);

    boolean existsByOwnerTenantIdAndTargetTenantIdAndReportCode(UUID ownerId, UUID targetId, String reportCode);

    @Query("SELECT CASE WHEN COUNT(sp) > 0 THEN true ELSE false END FROM ReportSharePermissionEntity sp WHERE sp.ownerTenant.id = :ownerId AND sp.targetTenant.id = :targetId AND sp.reportCode = :reportCode AND (sp.expiresAt IS NULL OR sp.expiresAt > CURRENT_TIMESTAMP)")
    boolean checkCrossTenantAccess(@Param("ownerId") UUID ownerId, @Param("targetId") UUID targetId, @Param("reportCode") String reportCode);
}
"@

# GrantSharePermissionRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\dto\GrantSharePermissionRequest.java" -Value @"
package com.reportplatform.core.sharepermission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrantSharePermissionRequest {

    @NotNull(message = "ownerTenantId is required")
    private UUID ownerTenantId;

    @NotNull(message = "targetTenantId is required")
    private UUID targetTenantId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    private Instant expiresAt;
}
"@

# SharePermissionResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\dto\SharePermissionResponse.java" -Value @"
package com.reportplatform.core.sharepermission.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SharePermissionResponse {
    private UUID id;
    private UUID ownerTenantId;
    private UUID targetTenantId;
    private String reportCode;
    private Instant expiresAt;
    private Instant createdAt;
}
"@

# SharePermissionController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionController.java" -Value @"
package com.reportplatform.core.sharepermission;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/share-permissions")
@RequiredArgsConstructor
public class SharePermissionController {

    private final SharePermissionService sharePermissionService;

    @PostMapping
    public ResponseEntity<ApiResponse<SharePermissionResponse>> grantSharePermission(
            @Valid @RequestBody GrantSharePermissionRequest request) {
        SharePermissionResponse response = sharePermissionService.grantSharePermission(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }
}
"@

# SharePermissionService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\sharepermission\SharePermissionService.java" -Value @"
package com.reportplatform.core.sharepermission;

import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SharePermissionService {

    private final SharePermissionRepository sharePermissionRepository;
    private final TenantRepository tenantRepository;
    // private final AuditLogService auditLogService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Owner tenant exists
     * - Target tenant exists
     * - Permission does not already exist
     *
     * STEP 1: Check owner tenant exists -> throw 404 TENANT_NOT_FOUND
     * STEP 2: Check target tenant exists -> throw 404 TENANT_NOT_FOUND
     * STEP 3: Check permission doesn't exist -> throw 409 PERMISSION_ALREADY_EXISTS
     * STEP 4: Create share permission
     * STEP 5: Record audit log "SHARE_PERMISSION_GRANTED"
     *
     * POST-CONDITIONS:
     * - Share permission is created
     * - Audit log entry is recorded
     *
     * EXCEPTIONS:
     * - SHARE_001: Owner tenant not found (404 NOT_FOUND)
     * - SHARE_002: Target tenant not found (404 NOT_FOUND)
     * - SHARE_003: Permission already exists (409 PERMISSION_ALREADY_EXISTS)
     */
    @Transactional
    public SharePermissionResponse grantSharePermission(GrantSharePermissionRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Owner tenant exists
     * - Target tenant exists
     * - Report code is specified
     *
     * STEP 1: Check if valid permission exists (not expired)
     * STEP 2: Return true if permission exists, false otherwise
     *
     * EXCEPTIONS:
     * - None (returns boolean)
     */
    public boolean checkCrossTenantAccess(UUID ownerTenantId, UUID targetTenantId, String reportCode) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 8. FEATURE: incomingdata
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\incomingdata"

# IncomingDataEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataEntity.java" -Value @"
package com.reportplatform.core.incomingdata;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.job.ReportJobEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "incoming_data")
public class IncomingDataEntity extends BaseEntity {

    @Column(name = "correlation_id", length = 128, nullable = false, unique = true)
    private String correlationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "payload", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claimed_by_job_id")
    private ReportJobEntity claimedByJob;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
"@

# IncomingDataRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataRepository.java" -Value @"
package com.reportplatform.core.incomingdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IncomingDataRepository extends JpaRepository<IncomingDataEntity, UUID> {

    Optional<IncomingDataEntity> findByCorrelationId(String correlationId);

    @Query("SELECT id FROM IncomingDataEntity id WHERE id.correlationId = :correlationId AND id.claimedByJob IS NULL AND id.expiresAt > CURRENT_TIMESTAMP")
    Optional<IncomingDataEntity> findWaitingByCorrelationId(@Param("correlationId") String correlationId);

    @Modifying
    @Query("UPDATE IncomingDataEntity id SET id.claimedByJob = :job WHERE id.id = :dataId")
    void markResolved(@Param("dataId") UUID dataId, @Param("job") ReportJobEntity job);

    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.expiresAt < :now")
    void deleteExpired(@Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM IncomingDataEntity id WHERE id.claimedByJob IS NOT NULL AND id.claimedByJob.completedAt < :cutoff")
    void deleteClaimedOlderThan(@Param("cutoff") Instant cutoff);
}
"@

# IncomingDataService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataService.java" -Value @"
package com.reportplatform.core.incomingdata;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IncomingDataService {

    private final IncomingDataRepository incomingDataRepository;

    /**
     * STEP 1: Save incoming data with TTL (1 hour default)
     * STEP 2: Return saved entity
     */
    @Transactional
    public IncomingDataEntity save(IncomingDataEntity data) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Find unclaimed data by correlationId where expiresAt > now()
     * STEP 2: Return Optional
     */
    public java.util.Optional<IncomingDataEntity> findWaitingByCorrelationId(String correlationId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Update claimed_by_job_id for the data
     */
    @Transactional
    public void markResolved(UUID dataId, ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# IncomingDataCleanupScheduler.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\incomingdata\IncomingDataCleanupScheduler.java" -Value @"
package com.reportplatform.core.incomingdata;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncomingDataCleanupScheduler {

    private final IncomingDataRepository incomingDataRepository;

    @Scheduled(cron = "0 0 * * * *") // Every hour
    @Transactional
    public void cleanupExpiredIncomingData() {
        throw new UnsupportedOperationException("pending");
    }

    @Scheduled(cron = "0 0 3 * * *") // Daily at 3 AM
    @Transactional
    public void cleanupClaimedOldData() {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 9. FEATURE: job (core feature - largest)
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto"
New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\client\dto"

# ReportJobEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\ReportJobEntity.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_job")
public class ReportJobEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_definition_version_id", nullable = false)
    private ReportDefinitionVersionEntity reportDefinitionVersion;

    @Column(name = "correlation_id", length = 128)
    private String correlationId;

    @Column(name = "channel_requested", length = 8, nullable = false)
    @Enumerated(EnumType.STRING)
    private ChannelRequested channelRequested;

    @Column(name = "channel_resolved", length = 8)
    @Enumerated(EnumType.STRING)
    private ChannelResolved channelResolved;

    @Column(name = "auto_decision_reason", length = 64)
    private String autoDecisionReason;

    @Column(name = "params", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String params;

    @Column(name = "delivery_preference", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deliveryPreference;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private JobStatus status;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "result_id")
    private java.util.UUID resultId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    public enum ChannelRequested {
        AUTO, HTTP, KAFKA
    }

    public enum ChannelResolved {
        HTTP, KAFKA
    }

    public enum JobStatus {
        PENDING, RESOLVING_DATA, PROCESSING, RENDERING,
        AWAITING_RETRY, DEAD_LETTER, SUCCESS, FAILED, CANCELLED
    }
}
"@

# JobStatusHistoryEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobStatusHistoryEntity.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "job_status_history")
public class JobStatusHistoryEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobEntity job;

    @Column(name = "from_status", length = 20)
    @Enumerated(EnumType.STRING)
    private ReportJobEntity.JobStatus fromStatus;

    @Column(name = "to_status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportJobEntity.JobStatus toStatus;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "actor_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ActorType actorType;

    public enum ActorType {
        SYSTEM, CONSUMER, ADMIN
    }
}
"@

# RetryAttemptEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\RetryAttemptEntity.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "retry_attempt")
public class RetryAttemptEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private ReportJobEntity job;

    @Column(name = "attempt_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AttemptType attemptType;

    @Column(name = "attempt_number", nullable = false)
    private Short attemptNumber;

    @Column(name = "error_code", length = 32)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    public enum AttemptType {
        PULL, PUSH, WEBHOOK, STORAGE_UPLOAD
    }
}
"@

# DeadLetterRecordEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\DeadLetterRecordEntity.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "dead_letter_record")
public class DeadLetterRecordEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private ReportJobEntity job;

    @Column(name = "failed_step", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private RetryAttemptEntity.AttemptType failedStep;

    @Column(name = "attempt_count", nullable = false)
    private Short attemptCount;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private DeadLetterStatus status;

    @Column(name = "discard_reason", columnDefinition = "TEXT")
    private String discardReason;

    @Column(name = "resolved_by_admin_id")
    private java.util.UUID resolvedByAdminId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public enum DeadLetterStatus {
        PENDING_REVIEW, RETRIED, DISCARDED
    }
}
"@

# ReportResultEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\ReportResultEntity.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_result")
public class ReportResultEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false, unique = true)
    private ReportJobEntity job;

    @Column(name = "storage_key", length = 512, nullable = false)
    private String storageKey;

    @Column(name = "output_format", length = 8, nullable = false)
    private String outputFormat;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "checksum", length = 64)
    private String checksum;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ResultStatus status;

    @Column(name = "ttl_expires_at", nullable = false)
    private Instant ttlExpiresAt;

    public enum ResultStatus {
        AVAILABLE, EXPIRED
    }
}
"@

# JobStatusHistoryRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobStatusHistoryRepository.java" -Value @"
package com.reportplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JobStatusHistoryRepository extends JpaRepository<JobStatusHistoryEntity, UUID> {
}
"@

# RetryAttemptRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\RetryAttemptRepository.java" -Value @"
package com.reportplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RetryAttemptRepository extends JpaRepository<RetryAttemptEntity, UUID> {

    @Modifying
    @Query("DELETE FROM RetryAttemptEntity ra WHERE ra.job.id = :jobId AND ra.attemptType = :type")
    void resetCounter(@Param("jobId") UUID jobId, @Param("type") RetryAttemptEntity.AttemptType type);
}
"@

# DeadLetterRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\DeadLetterRepository.java" -Value @"
package com.reportplatform.core.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeadLetterRepository extends JpaRepository<DeadLetterRecordEntity, UUID> {

    Optional<DeadLetterRecordEntity> findByJobId(UUID jobId);

    @Query("SELECT dl FROM DeadLetterRecordEntity dl WHERE dl.status = :status")
    Page<DeadLetterRecordEntity> findByStatus(@Param("status") DeadLetterRecordEntity.DeadLetterStatus status, Pageable pageable);

    @Query("SELECT COUNT(dl) > 0 FROM DeadLetterRecordEntity dl WHERE dl.job.id = :jobId AND dl.status = 'PENDING_REVIEW'")
    boolean hasPendingReview(@Param("jobId") UUID jobId);
}
"@

# ReportResultRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\ReportResultRepository.java" -Value @"
package com.reportplatform.core.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReportResultRepository extends JpaRepository<ReportResultEntity, UUID> {

    Optional<ReportResultEntity> findByJobId(UUID jobId);

    @Modifying
    @Query("UPDATE ReportResultEntity rr SET rr.status = 'EXPIRED' WHERE rr.ttlExpiresAt < :now")
    void markExpired(@Param("now") Instant now);
}
"@

# ============================================
# 10. JOB DTOs
# ============================================

# DeliveryPreference.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\DeliveryPreference.java" -Value @"
package com.reportplatform.core.job.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPreference {
    private String webhookUrl;
    private Boolean useKafkaTopic;
    private Boolean allowPolling;
}
"@

# GenerateReportRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\GenerateReportRequest.java" -Value @"
package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.reportplatform.core.job.ReportJobEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateReportRequest {

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    private String version;

    @NotNull(message = "params is required")
    private JsonNode params;

    @Builder.Default
    private ReportJobEntity.ChannelRequested channel = ReportJobEntity.ChannelRequested.AUTO;

    private String outputFormat;

    private Integer expectedRecordCount;

    private Integer clientTimeoutMs;

    private DeliveryPreference deliveryPreference;
}
"@

# GenerateReportResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\GenerateReportResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GenerateReportResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
    private ReportJobEntity.ChannelResolved channelResolved;
    private String statusCheckUrl;
    private ReportResultDto result;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReportResultDto {
        private String downloadUrl;
        private String outputFormat;
        private Long fileSizeBytes;
        private String expiresAt;
    }
}
"@

# JobStatusResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\JobStatusResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JobStatusResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
    private ReportJobEntity.ChannelResolved channelResolved;
    private Instant createdAt;
    private Instant startedAt;
    private Instant completedAt;
    private ResultDto result;
    private String failureReason;
    private DeadLetterInfoDto deadLetterInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResultDto {
        private String downloadUrl;
        private String expiresAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeadLetterInfoDto {
        private String failedStep;
        private Short attemptCount;
        private String lastErrorMessage;
    }
}
"@

# JobSummaryResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\JobSummaryResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JobSummaryResponse {
    private UUID reportRequestId;
    private UUID tenantId;
    private String reportCode;
    private ReportJobEntity.JobStatus status;
    private Instant createdAt;
    private Instant completedAt;
}
"@

# CancelJobResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\CancelJobResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelJobResponse {
    private UUID reportRequestId;
    private ReportJobEntity.JobStatus status;
}
"@

# DownloadUrlResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\DownloadUrlResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DownloadUrlResponse {
    private String downloadUrl;
    private String expiresAt;
}
"@

# ForceCancelJobRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\ForceCancelJobRequest.java" -Value @"
package com.reportplatform.core.job.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForceCancelJobRequest {
    @NotBlank(message = "reason is required")
    private String reason;
}
"@

# DeadLetterSummaryResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\DeadLetterSummaryResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.job.DeadLetterRecordEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeadLetterSummaryResponse {
    private UUID id;
    private UUID jobId;
    private String failedStep;
    private Short attemptCount;
    private DeadLetterRecordEntity.DeadLetterStatus status;
    private Instant createdAt;
}
"@

# RetryDeadLetterResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\RetryDeadLetterResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetryDeadLetterResponse {
    private UUID jobId;
    private ReportJobEntity.JobStatus status;
}
"@

# DiscardDeadLetterRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\DiscardDeadLetterRequest.java" -Value @"
package com.reportplatform.core.job.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscardDeadLetterRequest {
    @NotBlank(message = "discardReason is required")
    private String discardReason;
}
"@

# DiscardDeadLetterResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\dto\DiscardDeadLetterResponse.java" -Value @"
package com.reportplatform.core.job.dto;

import com.reportplatform.core.job.ReportJobEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscardDeadLetterResponse {
    private UUID jobId;
    private ReportJobEntity.JobStatus status;
}
"@

# ============================================
# 11. JOB CONTROLLERS
# ============================================

# JobController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobController.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.job.dto.CancelJobResponse;
import com.reportplatform.core.job.dto.DownloadUrlResponse;
import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.dto.GenerateReportResponse;
import com.reportplatform.core.job.dto.JobStatusResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<GenerateReportResponse>> generateReport(
            @Valid @RequestBody GenerateReportRequest request) {
        GenerateReportResponse response = jobService.generateReport(request);
        HttpStatus status = response.getStatus() == null ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(ApiResponse.success(response));
    }

    @GetMapping("/jobs/{reportRequestId}")
    public ResponseEntity<ApiResponse<JobStatusResponse>> getJobStatus(
            @PathVariable UUID reportRequestId) {
        JobStatusResponse response = jobService.getJobStatus(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/jobs/{reportRequestId}/cancel")
    public ResponseEntity<ApiResponse<CancelJobResponse>> cancelJob(
            @PathVariable UUID reportRequestId) {
        CancelJobResponse response = jobService.cancelJob(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/jobs/{reportRequestId}/download-url")
    public ResponseEntity<ApiResponse<DownloadUrlResponse>> refreshDownloadUrl(
            @PathVariable UUID reportRequestId) {
        DownloadUrlResponse response = jobService.refreshDownloadUrl(reportRequestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# JobAdminController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobAdminController.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.ForceCancelJobRequest;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/jobs")
@RequiredArgsConstructor
public class JobAdminController {

    private final JobQueryService jobQueryService;
    private final JobService jobService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<JobSummaryResponse>>> listJobs(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String reportCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<JobSummaryResponse> response = jobQueryService.listJobs(tenantId, reportCode, status, from, to, page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/force-cancel")
    public ResponseEntity<ApiResponse<JobSummaryResponse>> forceCancelJob(
            @PathVariable UUID id,
            @Valid @RequestBody ForceCancelJobRequest request) {
        JobSummaryResponse response = jobService.forceCancelJob(id, request.getReason());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# DeadLetterController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\DeadLetterController.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.DeadLetterSummaryResponse;
import com.reportplatform.core.job.dto.DiscardDeadLetterRequest;
import com.reportplatform.core.job.dto.DiscardDeadLetterResponse;
import com.reportplatform.core.job.dto.RetryDeadLetterResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/dead-letters")
@RequiredArgsConstructor
public class DeadLetterController {

    private final DeadLetterService deadLetterService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<DeadLetterSummaryResponse>>> listDeadLetters(
            @RequestParam(required = false) DeadLetterRecordEntity.DeadLetterStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<DeadLetterSummaryResponse> response = deadLetterService.listDeadLetters(status, page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<ApiResponse<RetryDeadLetterResponse>> retryDeadLetter(
            @PathVariable UUID id) {
        RetryDeadLetterResponse response = deadLetterService.retryDeadLetter(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/discard")
    public ResponseEntity<ApiResponse<DiscardDeadLetterResponse>> discardDeadLetter(
            @PathVariable UUID id,
            @Valid @RequestBody DiscardDeadLetterRequest request) {
        DiscardDeadLetterResponse response = deadLetterService.discardDeadLetter(id, request.getDiscardReason());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# ============================================
# 12. JOB SERVICES
# ============================================

# JobService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobService.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.job.dto.CancelJobResponse;
import com.reportplatform.core.job.dto.DownloadUrlResponse;
import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.dto.GenerateReportResponse;
import com.reportplatform.core.job.dto.JobStatusResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;
    private final JobStatusHistoryRepository statusHistoryRepository;
    private final ReportResultRepository reportResultRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;
    private final ReportDefinitionRepository reportDefinitionRepository;
    private final ReportDefinitionVersionRepository versionRepository;
    private final ProviderRepository providerRepository;
    private final TenantRepository tenantRepository;
    private final ConsumerRepository consumerRepository;
    private final IncomingDataRepository incomingDataRepository;
    // private final QuotaService quotaService;
    // private final ChannelDecisionService channelDecisionService;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;
    // private final RetryService retryService;
    // private final AuditLogService auditLogService;
    // private final StorageService storageService;

    /**
     * PRE-CONDITIONS:
     * - Consumer API key is valid and active
     * - Tenant status is ACTIVE
     * - Quota not exceeded
     * - Report definition exists and is active
     * - Cross-tenant permission exists if applicable
     * - Params validate against schema
     *
     * STEP 1: Resolve consumer from API key -> throw 401 UNAUTHORIZED
     * STEP 2: Check tenant status -> throw 403 TENANT_SUSPENDED
     * STEP 3: Check quota (REQUEST_PER_MIN) -> throw 429 RATE_LIMIT_EXCEEDED
     * STEP 4: Resolve active version by reportCode/version -> throw 404 REPORT_DEFINITION_NOT_FOUND
     * STEP 5: Check cross-tenant access if owner != tenant -> throw 403 FORBIDDEN
     * STEP 6: Validate params against schema -> throw 400 INVALID_PARAMS
     * STEP 7: Decide channel (AUTO -> HTTP/KAFKA via ChannelDecisionService)
     * STEP 8: Create job with PENDING status
     * STEP 9: If HTTP, process synchronously -> return 200 with result
     * STEP 10: If KAFKA, submit async -> return 202 with statusCheckUrl
     *
     * POST-CONDITIONS:
     * - Job is created with status PENDING
     * - Status history entry is recorded
     * - If sync, result is generated and job completed
     *
     * EXCEPTIONS:
     * - JOB_001: Invalid API key (401 UNAUTHORIZED)
     * - JOB_002: Tenant suspended (403 TENANT_SUSPENDED)
     * - JOB_003: Rate limit exceeded (429 RATE_LIMIT_EXCEEDED)
     * - JOB_004: Report definition not found (404 NOT_FOUND)
     * - JOB_005: Cross-tenant access denied (403 FORBIDDEN)
     * - JOB_006: Invalid params (400 INVALID_PARAMS)
     * - JOB_007: Render failed (422 RENDER_FAILED)
     */
    @Transactional
    public GenerateReportResponse generateReport(GenerateReportRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to the consumer's tenant
     *
     * STEP 1: Resolve consumer -> throw 401 UNAUTHORIZED
     * STEP 2: Find job by ID -> throw 404 JOB_NOT_FOUND
     * STEP 3: Verify job tenant matches -> throw 403 FORBIDDEN
     * STEP 4: If SUCCESS, fetch result and regenerate presigned URL if near expiry
     * STEP 5: If DEAD_LETTER, include dead letter info
     * STEP 6: Return job status with appropriate fields
     *
     * POST-CONDITIONS:
     * - Job status is returned with all relevant data
     *
     * EXCEPTIONS:
     * - JOB_008: Job not found (404 NOT_FOUND)
     * - JOB_009: Access denied (403 FORBIDDEN)
     */
    public JobStatusResponse getJobStatus(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to consumer's tenant
     * - Job is in cancellable status (PENDING, RESOLVING_DATA, AWAITING_RETRY)
     *
     * STEP 1: Resolve consumer -> throw 401
     * STEP 2: Find job -> throw 404 JOB_NOT_FOUND
     * STEP 3: Verify tenant -> throw 403 FORBIDDEN
     * STEP 4: Check status is cancellable -> throw 409 JOB_NOT_CANCELLABLE
     * STEP 5: Cancel pending retry if exists
     * STEP 6: Transition status to CANCELLED
     * STEP 7: Record audit log
     *
     * POST-CONDITIONS:
     * - Job status is CANCELLED
     * - Status history entry is recorded
     *
     * EXCEPTIONS:
     * - JOB_010: Job not cancellable (409 JOB_NOT_CANCELLABLE)
     */
    @Transactional
    public CancelJobResponse cancelJob(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Consumer API key is valid
     * - Job exists
     * - Job belongs to consumer's tenant
     * - Job status is SUCCESS
     * - Result exists and is not expired
     *
     * STEP 1: Resolve consumer -> throw 401
     * STEP 2: Find job -> throw 404 JOB_NOT_FOUND
     * STEP 3: Verify tenant -> throw 403 FORBIDDEN
     * STEP 4: Check job status = SUCCESS -> throw 409 RESULT_NOT_READY
     * STEP 5: Check result status AVAILABLE and TTL not expired -> throw 410 RESULT_EXPIRED
     * STEP 6: Generate new presigned URL (15min TTL)
     *
     * POST-CONDITIONS:
     * - New presigned URL is generated
     *
     * EXCEPTIONS:
     * - JOB_011: Result not ready (409 RESULT_NOT_READY)
     * - JOB_012: Result expired (410 RESULT_EXPIRED)
     */
    public DownloadUrlResponse refreshDownloadUrl(UUID reportRequestId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has SUPER_ADMIN role
     * - Job exists
     * - Job is not in terminal status
     *
     * STEP 1: Find job -> throw 404 JOB_NOT_FOUND
     * STEP 2: Check status not terminal -> throw 409 JOB_ALREADY_TERMINAL
     * STEP 3: If PROCESSING/RENDERING, kill active task
     * STEP 4: Cancel pending retry
     * STEP 5: Transition status to CANCELLED
     * STEP 6: Record audit log
     *
     * POST-CONDITIONS:
     * - Job status is CANCELLED
     * - Active render task is killed
     *
     * EXCEPTIONS:
     * - JOB_013: Job already in terminal status (409 JOB_ALREADY_TERMINAL)
     */
    @Transactional
    public JobSummaryResponse forceCancelJob(UUID jobId, String reason) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Create job with PENDING status
     * STEP 2: Record initial status history
     * STEP 3: Set correlationId if provided
     */
    @Transactional
    public ReportJobEntity createJob(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Validate transition is allowed
     * STEP 2: Update status, set timestamps if terminal
     * STEP 3: Record status history
     */
    @Transactional
    public void transitionStatus(ReportJobEntity job, ReportJobEntity.JobStatus newStatus,
                                  JobStatusHistoryEntity.ActorType actorType, String reason) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# JobQueryService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobQueryService.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.JobSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobQueryService {

    private final JobRepository jobRepository;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     *
     * STEP 1: Build query with filters (tenantId, reportCode, status, from, to)
     * STEP 2: Count total items
     * STEP 3: Fetch paginated results
     * STEP 4: Map to JobSummaryResponse
     *
     * POST-CONDITIONS:
     * - Paginated job list is returned
     *
     * EXCEPTIONS:
     * - None
     */
    public PageResponse<JobSummaryResponse> listJobs(UUID tenantId, String reportCode,
                                                      String status, Instant from, Instant to,
                                                      int page, int pageSize) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ChannelDecisionService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\ChannelDecisionService.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.reportdefinition.ReportDefinitionVersionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChannelDecisionService {

    // private final PlatformConfigService platformConfigService;

    /**
     * PRE-CONDITIONS:
     * - Channel is AUTO
     * - Report definition version has template complexity and subReportCount
     *
     * STEP 1: Check signal priority order (5 signals):
     *   1. expectedRecordCount > threshold -> KAFKA
     *   2. templateComplexity HIGH or subReportCount > 3 -> KAFKA
     *   3. clientTimeoutMs < estimated render time -> KAFKA
     *   4. channelDefault = ASYNC -> KAFKA
     *   5. channelDefault = SYNC -> HTTP (default)
     * STEP 2: Return resolved channel and reason
     *
     * POST-CONDITIONS:
     * - Channel is resolved to HTTP or KAFKA
     *
     * EXCEPTIONS:
     * - None
     */
    public ChannelDecisionResult decide(ReportDefinitionVersionEntity version, GenerateReportRequest request) {
        throw new UnsupportedOperationException("pending");
    }

    public static class ChannelDecisionResult {
        public final ReportJobEntity.ChannelResolved channel;
        public final String reason;

        public ChannelDecisionResult(ReportJobEntity.ChannelResolved channel, String reason) {
            this.channel = channel;
            this.reason = reason;
        }
    }
}
"@

# DataResolutionService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\DataResolutionService.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DataResolutionService {

    private final IncomingDataRepository incomingDataRepository;
    private final JobRepository jobRepository;
    // private final PullCallbackClient pullCallbackClient;
    // private final RetryService retryService;

    /**
     * PRE-CONDITIONS:
     * - Job exists and is PENDING
     * - Report definition has provider configured
     *
     * STEP 1: Check if data already pushed (correlationId match)
     * STEP 2: If found, mark resolved and transition to PROCESSING
     * STEP 3: If not found, transition to RESOLVING_DATA
     * STEP 4: If provider configured for PULL, invoke callback (UC-CORE-04)
     * STEP 5: If pull fails, schedule retry (UC-CORE-05)
     *
     * POST-CONDITIONS:
     * - Data is resolved or job is in RESOLVING_DATA/AWAITING_RETRY
     *
     * EXCEPTIONS:
     * - None (errors handled via retry/dead letter)
     */
    public void resolve(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Mark incoming data as claimed by job
     * STEP 2: Transition job to PROCESSING
     */
    @Transactional
    public void markResolved(ReportJobEntity job, String data) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# RenderService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\RenderService.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RenderService {

    private final JobRepository jobRepository;
    private final ReportResultRepository reportResultRepository;
    // private final JasperCompileService jasperCompileService;
    // private final JasperFillService jasperFillService;
    // private final JasperExportService jasperExportService;
    // private final StorageService storageService;

    /**
     * PRE-CONDITIONS:
     * - Job exists with data resolved
     * - Template exists and compiles
     *
     * STEP 1: Transition job to RENDERING
     * STEP 2: Compile template (use cache if checksum unchanged)
     * STEP 3: Fill report with data
     * STEP 4: Export to output format
     * STEP 5: Upload result to object storage
     * STEP 6: Save report_result with TTL
     * STEP 7: Transition job to SUCCESS
     * STEP 8: Send webhook if configured
     *
     * POST-CONDITIONS:
     * - Result is stored in object storage
     * - Job status is SUCCESS
     *
     * EXCEPTIONS:
     * - RENDER_001: Compile failed (422 RENDER_FAILED)
     * - RENDER_002: Fill failed (422 RENDER_FAILED)
     * - RENDER_003: Export failed (422 RENDER_FAILED)
     * - RENDER_004: Storage upload failed -> triggers retry
     */
    @Transactional
    public void render(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# RetryService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\RetryService.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RetryService {

    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    private final DeadLetterRepository deadLetterRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    /**
     * PRE-CONDITIONS:
     * - Job is in RESOLVING_DATA or PROCESSING state
     * - Error is transient (timeout, 5xx)
     *
     * STEP 1: Record retry attempt
     * STEP 2: Calculate next retry time (backoff algorithm)
     * STEP 3: If max attempts exceeded, move to DEAD_LETTER
     * STEP 4: Else transition to AWAITING_RETRY with next_retry_at
     *
     * POST-CONDITIONS:
     * - Retry attempt is recorded
     * - Job is in AWAITING_RETRY or DEAD_LETTER
     *
     * EXCEPTIONS:
     * - None
     */
    @Transactional
    public void scheduleRetry(ReportJobEntity job, RetryAttemptEntity.AttemptType type, Exception error) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Transition job to RESOLVING_DATA or PROCESSING
     * STEP 2: Execute the failed step again
     */
    @Transactional
    public void executeImmediately(ReportJobEntity job, RetryAttemptEntity.AttemptType failedStep) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# JobRetryScheduler.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobRetryScheduler.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class JobRetryScheduler {

    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    // private final DataResolutionService dataResolutionService;
    // private final RenderService renderService;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollAwaitingRetry() {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# DeadLetterService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\DeadLetterService.java" -Value @"
package com.reportplatform.core.job;

import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.DeadLetterSummaryResponse;
import com.reportplatform.core.job.dto.DiscardDeadLetterResponse;
import com.reportplatform.core.job.dto.RetryDeadLetterResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final DeadLetterRepository deadLetterRepository;
    private final JobRepository jobRepository;
    private final RetryAttemptRepository retryAttemptRepository;
    // private final AuditLogService auditLogService;
    // private final RetryService retryService;

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     *
     * STEP 1: Build query with status filter
     * STEP 2: Fetch paginated results
     * STEP 3: Map to DeadLetterSummaryResponse
     *
     * POST-CONDITIONS:
     * - Paginated dead letter list is returned
     */
    public PageResponse<DeadLetterSummaryResponse> listDeadLetters(DeadLetterRecordEntity.DeadLetterStatus status,
                                                                    int page, int pageSize) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Dead letter exists
     * - Dead letter is PENDING_REVIEW
     *
     * STEP 1: Find dead letter -> throw 404 NOT_FOUND
     * STEP 2: Check status PENDING_REVIEW -> throw 409 ALREADY_RESOLVED
     * STEP 3: Reset retry counter
     * STEP 4: Transition job to AWAITING_RETRY
     * STEP 5: Mark dead letter as RETRIED
     * STEP 6: Execute failed step immediately
     * STEP 7: Record audit log
     *
     * POST-CONDITIONS:
     * - Job is in AWAITING_RETRY
     * - Dead letter status is RETRIED
     *
     * EXCEPTIONS:
     * - DLQ_001: Dead letter not found (404 NOT_FOUND)
     * - DLQ_002: Already resolved (409 ALREADY_RESOLVED)
     */
    @Transactional
    public RetryDeadLetterResponse retryDeadLetter(UUID dlqId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     * - Dead letter exists
     * - Dead letter is PENDING_REVIEW
     *
     * STEP 1: Find dead letter -> throw 404 NOT_FOUND
     * STEP 2: Check status PENDING_REVIEW -> throw 409 ALREADY_RESOLVED
     * STEP 3: Transition job to FAILED
     * STEP 4: Mark dead letter as DISCARDED with reason
     * STEP 5: Record audit log
     *
     * POST-CONDITIONS:
     * - Job status is FAILED
     * - Dead letter status is DISCARDED
     *
     * EXCEPTIONS:
     * - DLQ_003: Already resolved (409 ALREADY_RESOLVED)
     */
    @Transactional
    public DiscardDeadLetterResponse discardDeadLetter(UUID dlqId, String discardReason) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 13. ADDITIONAL JOB COMPONENTS
# ============================================

# JobRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobRepository.java" -Value @"
package com.reportplatform.core.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<ReportJobEntity, UUID> {

    @Query("SELECT j FROM ReportJobEntity j WHERE j.tenant.id = :tenantId AND j.status = 'ACTIVE'")
    Page<ReportJobEntity> findActiveByTenant(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("SELECT CASE WHEN COUNT(j) > 0 THEN true ELSE false END FROM ReportJobEntity j WHERE j.tenant.id = :tenantId AND j.status IN ('PENDING', 'RESOLVING_DATA', 'PROCESSING', 'RENDERING', 'AWAITING_RETRY')")
    boolean existsActiveByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.correlationId = :correlationId AND j.status = 'RESOLVING_DATA'")
    Optional<ReportJobEntity> findWaitingByCorrelationId(@Param("correlationId") String correlationId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.id = :id AND j.tenant.id = :tenantId")
    Optional<ReportJobEntity> findByIdAndTenantId(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @Query("SELECT j FROM ReportJobEntity j WHERE j.status = 'AWAITING_RETRY' AND j.updatedAt <= :now")
    Page<ReportJobEntity> findAwaitingRetry(@Param("now") Instant now, Pageable pageable);

    @Query("SELECT j FROM ReportJobEntity j WHERE " +
           "(:tenantId IS NULL OR j.tenant.id = :tenantId) AND " +
           "(:reportCode IS NULL OR j.reportDefinitionVersion.reportDefinition.reportCode = :reportCode) AND " +
           "(:status IS NULL OR j.status = :status) AND " +
           "(:from IS NULL OR j.createdAt >= :from) AND " +
           "(:to IS NULL OR j.createdAt <= :to)")
    Page<ReportJobEntity> findWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("reportCode") String reportCode,
            @Param("status") ReportJobEntity.JobStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
"@

# WebhookDeliveryService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\WebhookDeliveryService.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    /**
     * PRE-CONDITIONS:
     * - Job is SUCCESS
     * - deliveryPreference.webhookUrl is configured
     *
     * STEP 1: Build webhook payload with job result
     * STEP 2: Send async HTTP POST to webhookUrl
     * STEP 3: On failure, log but don't affect job status
     *
     * EXCEPTIONS:
     * - None (failure is logged but job status remains SUCCESS)
     */
    public void sendWebhook(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# AsyncJobDispatcher.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\AsyncJobDispatcher.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AsyncJobDispatcher {

    // private final KafkaProducerService kafkaProducerService;

    /**
     * PRE-CONDITIONS:
     * - Channel resolved = KAFKA
     * - Job is PENDING
     *
     * STEP 1: Publish ReportJobCreatedEvent to Kafka
     * STEP 2: Update job status
     *
     * POST-CONDITIONS:
     * - Job is submitted to Kafka for async processing
     */
    public void submit(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Resume processing of job (called after data resolved or retry)
     */
    public void resume(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# JobAsyncConsumer.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\JobAsyncConsumer.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobAsyncConsumer {

    private final JobService jobService;
    private final DataResolutionService dataResolutionService;
    private final RenderService renderService;
    private final RetryService retryService;

    @KafkaListener(topics = "report-request", groupId = "report-platform")
    public void processJob(String message) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ResultCleanupScheduler.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\job\ResultCleanupScheduler.java" -Value @"
package com.reportplatform.core.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class ResultCleanupScheduler {

    private final ReportResultRepository reportResultRepository;
    // private final StorageService storageService;

    @Scheduled(cron = "0 0 2 * * *") // Daily at 2 AM
    @Transactional
    public void cleanupExpiredResults() {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 14. FEATURE: auditlog
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\dto"

# AuditLogEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogEntity.java" -Value @"
package com.reportplatform.core.auditlog;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "audit_log")
public class AuditLogEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private TenantEntity tenant;

    @Column(name = "actor_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ActorType actorType;

    @Column(name = "actor_id", length = 128)
    private String actorId;

    @Column(name = "action", length = 64, nullable = false)
    private String action;

    @Column(name = "target_entity_type", length = 32)
    private String targetEntityType;

    @Column(name = "target_entity_id")
    private java.util.UUID targetEntityId;

    @Column(name = "detail", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String detail;

    @Column(name = "result", length = 8, nullable = false)
    @Enumerated(EnumType.STRING)
    private AuditResult result;

    public enum ActorType {
        ADMIN, CONSUMER, PROVIDER, SYSTEM
    }

    public enum AuditResult {
        SUCCESS, FAIL
    }
}
"@

# AuditLogRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogRepository.java" -Value @"
package com.reportplatform.core.auditlog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {

    @Query("SELECT a FROM AuditLogEntity a WHERE " +
           "(:tenantId IS NULL OR a.tenant.id = :tenantId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:actorType IS NULL OR a.actorType = :actorType) AND " +
           "(:from IS NULL OR a.createdAt >= :from) AND " +
           "(:to IS NULL OR a.createdAt <= :to)")
    Page<AuditLogEntity> findWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("action") String action,
            @Param("actorType") AuditLogEntity.ActorType actorType,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
"@

# AuditLogResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\dto\AuditLogResponse.java" -Value @"
package com.reportplatform.core.auditlog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.auditlog.AuditLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditLogResponse {
    private UUID id;
    private UUID tenantId;
    private AuditLogEntity.ActorType actorType;
    private String actorId;
    private String action;
    private String targetEntityType;
    private UUID targetEntityId;
    private AuditLogEntity.AuditResult result;
    private Instant createdAt;
}
"@

# AuditLogController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogController.java" -Value @"
package com.reportplatform.core.auditlog;

import com.reportplatform.core.auditlog.dto.AuditLogResponse;
import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> queryAuditLog(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) AuditLogEntity.ActorType actorType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<AuditLogResponse> response = auditLogService.queryAuditLog(tenantId, action, actorType, from, to, page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# AuditLogService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\auditlog\AuditLogService.java" -Value @"
package com.reportplatform.core.auditlog;

import com.reportplatform.core.auditlog.dto.AuditLogResponse;
import com.reportplatform.core.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * STEP 1: Create audit log entry
     * STEP 2: Save to database
     *
     * POST-CONDITIONS:
     * - Audit log entry is recorded
     */
    @Transactional
    public void record(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
                       String action, String targetEntityType, UUID targetEntityId,
                       String detail, AuditLogEntity.AuditResult result) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * Convenience method for SUCCESS audit
     */
    public void recordSuccess(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
                               String action, String targetEntityType, UUID targetEntityId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * PRE-CONDITIONS:
     * - Admin user has OPERATOR role or higher
     *
     * STEP 1: Build query with filters
     * STEP 2: Count total items
     * STEP 3: Fetch paginated results
     * STEP 4: Map to AuditLogResponse
     *
     * POST-CONDITIONS:
     * - Paginated audit log is returned
     */
    public PageResponse<AuditLogResponse> queryAuditLog(UUID tenantId, String action,
                                                         AuditLogEntity.ActorType actorType,
                                                         Instant from, Instant to,
                                                         int page, int pageSize) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 15. FEATURE: admin
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\dto"

# AdminUserEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\AdminUserEntity.java" -Value @"
package com.reportplatform.core.admin;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "admin_user")
public class AdminUserEntity extends BaseEntity {

    @Column(name = "username", length = 64, nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", length = 255, nullable = false)
    private String passwordHash;

    @Column(name = "role", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AdminRole role;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AdminStatus status;

    public enum AdminRole {
        SUPER_ADMIN, OPERATOR
    }

    public enum AdminStatus {
        ACTIVE, DISABLED
    }
}
"@

# AdminUserRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\AdminUserRepository.java" -Value @"
package com.reportplatform.core.admin;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdminUserRepository extends JpaRepository<AdminUserEntity, UUID> {

    Optional<AdminUserEntity> findByUsernameAndStatus(String username, AdminUserEntity.AdminStatus status);

    Optional<AdminUserEntity> findByUsername(String username);
}
"@

# AdminLoginRequest.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\dto\AdminLoginRequest.java" -Value @"
package com.reportplatform.core.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginRequest {

    @NotBlank(message = "username is required")
    private String username;

    @NotBlank(message = "password is required")
    private String password;
}
"@

# AdminLoginResponse.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\dto\AdminLoginResponse.java" -Value @"
package com.reportplatform.core.admin.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminLoginResponse {
    private String accessToken;
    private String tokenType;
    private String username;
    private String role;
}
"@

# AdminAuthController.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\AdminAuthController.java" -Value @"
package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import com.reportplatform.core.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminUserService adminUserService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AdminLoginResponse>> login(
            @Valid @RequestBody AdminLoginRequest request) {
        AdminLoginResponse response = adminUserService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
"@

# AdminUserService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\admin\AdminUserService.java" -Value @"
package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final AdminUserRepository adminUserRepository;
    // private final JwtTokenProvider jwtTokenProvider;
    // private final PasswordEncoder passwordEncoder;

    /**
     * PRE-CONDITIONS:
     * - Username exists
     * - Password matches
     * - Account status is ACTIVE
     *
     * STEP 1: Find admin by username -> throw 401 UNAUTHORIZED
     * STEP 2: Verify password -> throw 401 UNAUTHORIZED
     * STEP 3: Check status ACTIVE -> throw 403 ACCOUNT_DISABLED
     * STEP 4: Generate JWT token
     *
     * POST-CONDITIONS:
     * - JWT token is generated and returned
     *
     * EXCEPTIONS:
     * - AUTH_001: Invalid credentials (401 UNAUTHORIZED)
     * - AUTH_002: Account disabled (403 ACCOUNT_DISABLED)
     */
    public AdminLoginResponse login(AdminLoginRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

# ============================================
# 16. FEATURE: platformconfig
# ============================================

New-Item -ItemType Directory -Force -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\platformconfig"

# PlatformConfigEntity.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigEntity.java" -Value @"
package com.reportplatform.core.platformconfig;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "platform_config")
public class PlatformConfigEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private TenantEntity tenant;

    @Column(name = "config_key", length = 128, nullable = false)
    private String configKey;

    @Column(name = "config_value", columnDefinition = "TEXT", nullable = false)
    private String configValue;

    @Column(name = "is_global", nullable = false)
    private Boolean isGlobal;
}
"@

# PlatformConfigRepository.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigRepository.java" -Value @"
package com.reportplatform.core.platformconfig;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlatformConfigRepository extends JpaRepository<PlatformConfigEntity, UUID> {

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.tenant.id = :tenantId AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findByTenantAndKey(@Param("tenantId") UUID tenantId, @Param("key") String key);

    @Query("SELECT pc FROM PlatformConfigEntity pc WHERE pc.isGlobal = true AND pc.configKey = :key")
    Optional<PlatformConfigEntity> findGlobalByKey(@Param("key") String key);
}
"@

# PlatformConfigService.java
Set-Content -Path "report-platform\platform-core\src\main\java\com\reportplatform\core\platformconfig\PlatformConfigService.java" -Value @"
package com.reportplatform.core.platformconfig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformConfigService {

    private final PlatformConfigRepository platformConfigRepository;

    /**
     * STEP 1: Try to find tenant-specific config
     * STEP 2: If not found, fallback to global config
     * STEP 3: Return config value or default
     *
     * POST-CONDITIONS:
     * - Config value is returned (global fallback if tenant not found)
     */
    public String getValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Get value as integer
     */
    public Integer getIntValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Get value as boolean
     */
    public Boolean getBooleanValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }
}
"@

Write-Host "Setup complete! All skeleton code generated." -ForegroundColor Green