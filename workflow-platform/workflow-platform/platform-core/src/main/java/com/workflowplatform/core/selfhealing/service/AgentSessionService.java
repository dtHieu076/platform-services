package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.dto.response.AgentSessionResponse;
import java.util.List;
import java.util.UUID;

public interface AgentSessionService {
    List<AgentSessionResponse> list(UUID envId, UUID failureId);

    List<AgentSessionResponse> listPending(UUID envId);

    AgentSessionResponse detail(UUID envId, UUID sessionId);

    AgentSessionResponse investigate(UUID envId, UUID failureId, UUID actorId);

    void cancel(UUID envId, UUID sessionId, String reason);

    AgentSessionResponse answer(UUID envId, UUID sessionId, String answer, UUID actorId);
}