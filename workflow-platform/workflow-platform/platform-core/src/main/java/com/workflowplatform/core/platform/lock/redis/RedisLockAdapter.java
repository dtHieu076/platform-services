package com.workflowplatform.core.platform.lock.redis;

import java.time.Duration;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import com.workflowplatform.core.shared.application.port.out.LockAcquisitionException;
import com.workflowplatform.core.shared.application.port.out.LockPort;

/** Redis lock provider using an owner token and atomic compare-and-delete release. */
public final class RedisLockAdapter implements LockPort {
    private static final Duration MAX_RETRY_PAUSE = Duration.ofMillis(50);
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisLockAdapter(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = Objects.requireNonNull(redisTemplate, "redisTemplate");
    }

    @Override
    public <T> T executeWithLock(
            String key,
            Duration waitTime,
            Duration leaseTime,
            Supplier<T> work) {
        String logicalKey = LockPort.requireKey(key);
        Duration requiredWait = LockPort.requireWaitTime(waitTime);
        Duration requiredLease = LockPort.requireLeaseTime(leaseTime);
        Supplier<T> requiredWork = LockPort.requireWork(work);

        String redisKey = RedisLockKey.of(logicalKey);
        String ownerToken = UUID.randomUUID().toString();
        long deadline = deadlineAfter(requiredWait);

        if (!acquire(redisKey, ownerToken, requiredLease, deadline)) {
            throw new LockAcquisitionException(logicalKey);
        }

        try {
            return requiredWork.get();
        } finally {
            release(redisKey, ownerToken);
        }
    }

    @Override
    public void executeWithLock(
            String key,
            Duration waitTime,
            Duration leaseTime,
            Runnable work) {
        Runnable requiredWork = LockPort.requireWork(work);
        executeWithLock(key, waitTime, leaseTime, () -> {
            requiredWork.run();
            return null;
        });
    }

    private boolean acquire(String redisKey, String token, Duration leaseTime, long deadline) {
        do {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(redisKey, token, leaseTime);
            if (Boolean.TRUE.equals(acquired)) {
                return true;
            }
            if (System.nanoTime() >= deadline) {
                return false;
            }
            LockSupport.parkNanos(retryPauseNanos(deadline));
            if (Thread.currentThread().isInterrupted()) {
                Thread.currentThread().interrupt();
                return false;
            }
        } while (true);
    }

    private void release(String redisKey, String token) {
        redisTemplate.execute(RELEASE_SCRIPT, Collections.singletonList(redisKey), token);
    }

    private long deadlineAfter(Duration waitTime) {
        if (waitTime.isZero()) {
            return System.nanoTime();
        }
        long now = System.nanoTime();
        long waitNanos;
        try {
            waitNanos = waitTime.toNanos();
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
        if (Long.MAX_VALUE - now < waitNanos) {
            return Long.MAX_VALUE;
        }
        return now + waitNanos;
    }

    private long retryPauseNanos(long deadline) {
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) {
            return 1L;
        }
        return Math.min(remaining, MAX_RETRY_PAUSE.toNanos());
    }
}
