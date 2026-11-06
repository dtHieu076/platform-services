package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Metrics cho WAL: sequence, lag, segment count. */
@Component
public class WalMetrics {

    private final ShardedWriteAheadLog wal;
    private final AtomicLong lastAppended = new AtomicLong(0L);
    private final AtomicLong lastDurable = new AtomicLong(0L);
    private final AtomicLong durableLag = new AtomicLong(0L);

    public WalMetrics(ShardedWriteAheadLog wal, MeterRegistry registry) {
        this.wal = wal;

        Gauge.builder("zeebe.export.pipeline.wal.last_appended_sequence", lastAppended, AtomicLong::get)
                .description("Sequence cuối cùng đã append vào WAL")
                .register(registry);

        Gauge.builder("zeebe.export.pipeline.wal.last_durable_sequence", lastDurable, AtomicLong::get)
                .description("Sequence cuối cùng đã fsync")
                .register(registry);

        Gauge.builder("zeebe.export.pipeline.wal.durable_lag", durableLag, AtomicLong::get)
                .description("Số record chưa được fsync")
                .register(registry);
    }

    @Scheduled(fixedDelay = 1000L)
    public void sample() {
        lastAppended.set(wal.maxLastAppendedSequence());
        lastDurable.set(wal.maxLastDurableSequence());
        durableLag.set(wal.maxLastAppendedSequence() - wal.maxLastDurableSequence());
    }
}
