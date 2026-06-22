package com.reportplatform.core.infrastructure.redis;

import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class QuotaService {
    public void checkAndIncrement(UUID tenantId, String type, int limit) {
        // Mock quota tracking validation - no-op for mock environment
    }
    public void checkAndIncrement(UUID tenantId) {
        // Mock overloaded quota validation
    }
}
