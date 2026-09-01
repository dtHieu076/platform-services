package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;
import java.time.Instant;

public final class HeartbeatViewMapper {
    public HeartbeatView toView(boolean acknowledged, int extendedDeadlinesCount, Instant serverTimestamp, boolean requiresReregister) {
        return new HeartbeatView(acknowledged, extendedDeadlinesCount, serverTimestamp, requiresReregister);
    }
}
