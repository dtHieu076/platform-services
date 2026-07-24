package com.reportplatform.core.incomingdata.application.command;

/**
 * Scheduler gọi định kỳ để expire các bản ghi PENDING quá hạn.
 * {@code batchSize} = số bản ghi tối đa xử lý trong 1 lần chạy.
 */
public record PurgeExpiredCommand(int batchSize) {
    public PurgeExpiredCommand {
        if (batchSize <= 0 || batchSize > 5000) {
            throw new IllegalArgumentException("batchSize 1..5000, got " + batchSize);
        }
    }
    public static PurgeExpiredCommand of(int batchSize) { return new PurgeExpiredCommand(batchSize); }
}
