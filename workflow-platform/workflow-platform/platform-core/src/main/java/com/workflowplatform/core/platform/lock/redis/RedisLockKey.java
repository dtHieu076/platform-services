package com.workflowplatform.core.platform.lock.redis;

import com.workflowplatform.core.shared.application.port.out.LockPort;

/** Namespace builder for distributed lock keys. */
public final class RedisLockKey {
    private static final String PREFIX = "platform-lock:";

    private RedisLockKey() {
    }

    public static String of(String key) {
        return PREFIX + LockPort.requireKey(key);
    }
}
