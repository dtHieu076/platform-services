// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/infrastructure/redis/QuotaService.java

package com.reportplatform.core.infrastructure.redis;

import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuotaService {

    private final StringRedisTemplate redisTemplate;
    private final TenantRepository tenantRepository;

    public void checkAndIncrement(UUID tenantId) {
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BusinessException(
                        "QUOTA_001",
                        "Tenant not found: " + tenantId,
                        HttpStatus.NOT_FOUND));

        String dailyKey = "quota:tenant:" + tenantId + ":daily";
        String rateKey = "quota:tenant:" + tenantId + ":rate";

        // 1. Kiểm tra hạn mức ngày (Daily Quota)
        String dailyCountStr = redisTemplate.opsForValue().get(dailyKey);
        long dailyCount = dailyCountStr != null ? Long.parseLong(dailyCountStr) : 0L;
        if (dailyCount >= tenant.getMaxJobsPerDay()) {
            throw new BusinessException(
                    "QUOTA_002",
                    "Daily job execution limit (" + tenant.getMaxJobsPerDay() + ") reached for tenant "
                            + tenant.getTenantCode(),
                    HttpStatus.TOO_MANY_REQUESTS);
        }

        // 2. Kiểm tra tần suất yêu cầu trên phút (Rate Limit)
        String rateCountStr = redisTemplate.opsForValue().get(rateKey);
        long rateCount = rateCountStr != null ? Long.parseLong(rateCountStr) : 0L;
        if (rateCount >= tenant.getRequestRateLimitPerMin()) {
            throw new BusinessException(
                    "QUOTA_003",
                    "Request rate limit (" + tenant.getRequestRateLimitPerMin() + "/min) exceeded for tenant "
                            + tenant.getTenantCode(),
                    HttpStatus.TOO_MANY_REQUESTS);
        }

        // Tăng bộ đếm an toàn trong Redis
        redisTemplate.opsForValue().increment(dailyKey);
        if (dailyCountStr == null) {
            redisTemplate.expire(dailyKey, Duration.ofDays(1));
        }

        redisTemplate.opsForValue().increment(rateKey);
        if (rateCountStr == null) {
            redisTemplate.expire(rateKey, Duration.ofMinutes(1));
        }
    }
}