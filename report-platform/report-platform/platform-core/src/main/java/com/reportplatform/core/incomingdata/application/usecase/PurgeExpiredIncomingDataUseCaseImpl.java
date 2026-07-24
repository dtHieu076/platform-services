package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.command.PurgeExpiredCommand;
import com.reportplatform.core.incomingdata.application.port.in.PurgeExpiredIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.application.view.PurgeResultView;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Xử lý batch — được scheduler gọi định kỳ (VD 5 phút/lần).
 * Load batch → mark EXPIRED → save. Nếu 1 record fail thì skip, tiếp tục record khác.
 */
public final class PurgeExpiredIncomingDataUseCaseImpl implements PurgeExpiredIncomingDataUseCase {

    private final IncomingDataRepository repository;
    private final IncomingDataEventPublisher publisher;

    public PurgeExpiredIncomingDataUseCaseImpl(IncomingDataRepository r, IncomingDataEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public PurgeResultView execute(PurgeExpiredCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Instant now = Instant.now();
        List<IncomingData> batch = repository.findExpiredPending(now, cmd.batchSize());
        int purged = 0;
        for (IncomingData d : batch) {
            try {
                d.markExpired();
                IncomingData saved = repository.save(d);
                publisher.publishAll(saved.pullDomainEvents());
                purged++;
            } catch (RuntimeException ex) {
                // best-effort — skip bản ghi lỗi, tiếp tục
            }
        }
        return new PurgeResultView(purged, batch.size());
    }
}
