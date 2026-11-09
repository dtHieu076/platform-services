package com.workflowplatform.core.selfhealing.pipeline.agent;

import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.AgentModelPort;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.selfhealing.tool.ToolTestBase;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public abstract class AgentRunnerTestBase extends ToolTestBase {

    @Autowired
    protected AgentRunner runner;
    @Autowired
    protected AgentStepRepository stepRepo;

    // ── Helper: tạo FailureEntity + Session QUEUED (agent tự claim) ──

    protected AgentSessionEntity createSessionForFailure(FailureEntity f) {
        AgentSessionEntity s = AgentSessionEntity.create(
                f.getEnvironmentId(), f.getId(),
                "AGENT", "MANUAL",
                AutonomyLevel.L1,
                UUID.randomUUID(), "openai", "gpt-4o-mini",
                Map.of(), clock.now());
        s.setStatus(AgentSessionStatus.RUNNING); // giả lập claim
        s.setStartedAt(clock.now());
        s.setLeaseOwner("test-runner");
        s.setLeaseUntil(clock.now().plusSeconds(60));
        return sessionRepo.save(s);
    }

    // ── Helper: tạo 1 lượt model gọi tool ──

    protected AgentModelPort.ModelTurn turnWithTool(String tool, Map<String, Object> args) {
        return new AgentModelPort.ModelTurn(
                null,
                List.of(new AgentModelPort.ToolCallRequest("call-" + tool, tool, args)),
                100, 50, 200, "openai", "gpt-4o-mini");
    }

    // ── Helper: tạo 1 lượt model text (không tool) ──

    protected AgentModelPort.ModelTurn turnWithText(String text) {
        return new AgentModelPort.ModelTurn(
                text, List.of(), 100, 50, 200, "openai", "gpt-4o-mini");
    }

    // ── Helper: script model trả N lượt liên tiếp ──

    protected void scriptModel(AgentModelPort.ModelTurn... turns) {
        var stub = when(springAiModelAdapter.chat(any()));
        for (int i = 0; i < turns.length - 1; i++) {
            stub = stub.thenReturn(turns[i]);
        }
        stub.thenReturn(turns[turns.length - 1]);
    }
}