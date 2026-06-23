package com.reportplatform.core.provider;

import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.util.ApiKeyGenerator;
import com.reportplatform.core.infrastructure.security.util.HashService;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProviderServiceTest {

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private HashService hashService;

    @Mock
    private ApiKeyGenerator apiKeyGenerator;

    @InjectMocks
    private ProviderService providerService;

    @Test
    void testRegisterProvider_ThrowsException_WhenTenantNotFound() {
        UUID tenantId = UUID.randomUUID();
        RegisterProviderRequest request = RegisterProviderRequest.builder()
                .tenantId(tenantId)
                .callbackUrl("https://provider.internal/callback")
                .build();

        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            providerService.registerProvider(request);
        });

        assertEquals("PROV_001", exception.getErrorCode());
        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void testRegisterProvider_Success() {
        UUID tenantId = UUID.randomUUID();
        RegisterProviderRequest request = RegisterProviderRequest.builder()
                .tenantId(tenantId)
                .callbackUrl("https://provider.internal/callback")
                .pullRateLimitPerMin(60)
                .maxPayloadBytes(5242880L)
                .build();

        TenantEntity tenant = new TenantEntity();
        tenant.setId(tenantId);

        ProviderRegistrationEntity savedProvider = ProviderRegistrationEntity.builder()
                .tenant(tenant)
                .callbackUrl("https://provider.internal/callback")
                .apiKeyPrefix("prefix-12345")
                .status(ProviderRegistrationEntity.ProviderStatus.ACTIVE)
                .build();
        savedProvider.setId(UUID.randomUUID());

        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(apiKeyGenerator.generate()).thenReturn("raw-api-key-1234567890");
        when(hashService.hash("raw-api-key-1234567890")).thenReturn("hashed-api-key");
        when(providerRepository.save(any(ProviderRegistrationEntity.class))).thenReturn(savedProvider);

        ProviderRegistrationResponse response = providerService.registerProvider(request);

        assertNotNull(response);
        assertEquals("raw-api-key-1234567890", response.getApiKey());
        assertEquals(ProviderRegistrationEntity.ProviderStatus.ACTIVE, response.getStatus());
        verify(auditLogService, times(1)).recordSuccess(any(), any(), any(), any(), any(), any());
    }

    @Test
    void testRegenerateKey_ThrowsException_WhenProviderNotFound() {
        UUID providerId = UUID.randomUUID();

        when(providerRepository.findById(providerId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            providerService.regenerateKey(providerId);
        });

        assertEquals("PROV_003", exception.getErrorCode());
        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void testRegenerateKey_ThrowsException_WhenProviderRevoked() {
        UUID providerId = UUID.randomUUID();
        ProviderRegistrationEntity provider = ProviderRegistrationEntity.builder()
                .status(ProviderRegistrationEntity.ProviderStatus.REVOKED)
                .build();

        when(providerRepository.findById(providerId)).thenReturn(Optional.of(provider));

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            providerService.regenerateKey(providerId);
        });

        assertEquals("PROV_010", exception.getErrorCode());
        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
    }

    @Test
    void testRegenerateKey_Success() {
        UUID providerId = UUID.randomUUID();
        TenantEntity tenant = new TenantEntity();
        tenant.setId(UUID.randomUUID());

        ProviderRegistrationEntity provider = ProviderRegistrationEntity.builder()
                .tenant(tenant)
                .status(ProviderRegistrationEntity.ProviderStatus.ACTIVE)
                .build();

        when(providerRepository.findById(providerId)).thenReturn(Optional.of(provider));
        when(apiKeyGenerator.generate()).thenReturn("new-raw-key-123");
        when(hashService.hash("new-raw-key-123")).thenReturn("new-hash");

        ApiKeyIssuedResponse response = providerService.regenerateKey(providerId);

        assertNotNull(response);
        assertEquals("new-raw-key-123", response.getApiKey());
        verify(providerRepository, times(1)).save(provider);
        verify(auditLogService, times(1)).recordSuccess(any(), any(), any(), any(), any(), any());
    }
}