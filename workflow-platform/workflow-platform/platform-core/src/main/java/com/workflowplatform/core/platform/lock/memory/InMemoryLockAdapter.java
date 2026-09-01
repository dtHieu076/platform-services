package com.workflowplatform.core.platform.lock.memory;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import com.workflowplatform.core.shared.application.port.out.LockAcquisitionException;
import com.workflowplatform.core.shared.application.port.out.LockPort;

/**
 * Single-process lock provider.
 *
 * <p>The lease is validated for contract compatibility but is not used to
 * force-unlock a running thread. ReentrantLock ownership only permits the owner
 * thread to release safely.</p>
 */
public final class InMemoryLockAdapter implements LockPort {
    private final ConcurrentMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Override
    public <T> T executeWithLock(
            String key,
            Duration waitTime,
            Duration leaseTime,
            Supplier<T> work) {
        String requiredKey = LockPort.requireKey(key);
        Duration requiredWait = LockPort.requireWaitTime(waitTime);
        LockPort.requireLeaseTime(leaseTime);
        Supplier<T> requiredWork = LockPort.requireWork(work);

        ReentrantLock lock = locks.computeIfAbsent(requiredKey, ignored -> new ReentrantLock());
        boolean acquired = false;
        try {
            acquired = lock.tryLock(requiredWait.toNanos(), TimeUnit.NANOSECONDS);
            if (!acquired) {
                throw new LockAcquisitionException(requiredKey);
            }
            return requiredWork.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException(requiredKey, exception);
        } finally {
            if (acquired) {
                lock.unlock();
                removeUnusedLock(requiredKey, lock);
            }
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

    private void removeUnusedLock(String key, ReentrantLock lock) {
        if (!lock.isLocked() && !lock.hasQueuedThreads()) {
            locks.remove(key, lock);
        }
    }
}
