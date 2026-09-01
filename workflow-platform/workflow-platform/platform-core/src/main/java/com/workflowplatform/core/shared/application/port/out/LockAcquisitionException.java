package com.workflowplatform.core.shared.application.port.out;

/** Raised when a lock cannot be acquired within the declared wait time. */
public final class LockAcquisitionException extends RuntimeException {
    private final String lockKey;

    public LockAcquisitionException(String lockKey) {
        this(lockKey, null);
    }

    public LockAcquisitionException(String lockKey, Throwable cause) {
        super("LOCK_ACQUISITION_FAILED: " + LockPort.requireKey(lockKey), cause);
        this.lockKey = LockPort.requireKey(lockKey);
    }

    public String lockKey() {
        return lockKey;
    }
}
