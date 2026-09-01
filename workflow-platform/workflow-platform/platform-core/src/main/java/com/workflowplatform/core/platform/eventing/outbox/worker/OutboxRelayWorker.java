package com.workflowplatform.core.platform.eventing.outbox.worker;

import com.workflowplatform.core.platform.eventing.outbox.relay.OutboxRelay;
import java.util.Objects;
import org.springframework.scheduling.annotation.Scheduled;

public final class OutboxRelayWorker {
    private final OutboxRelay relay;

    public OutboxRelayWorker(OutboxRelay relay) {
        this.relay = Objects.requireNonNull(relay, "relay");
    }

    @Scheduled(fixedDelayString = "${platform.outbox.relay-delay-ms:1000}")
    public void relay() {
        relay.relayPending();
    }
}
