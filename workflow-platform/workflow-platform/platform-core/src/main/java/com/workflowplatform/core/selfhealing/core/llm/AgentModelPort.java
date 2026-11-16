package com.workflowplatform.core.selfhealing.core.llm;

import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/*
Cổng gọi model. Không định nghĩa ToolSpec riêng — dùng AgentTool.ToolSpec
để schema tool đi xuyên suốt đến LLM.
*/
public interface AgentModelPort {

  ModelTurn chat(ModelRequest req) throws ModelException;

  ProbeResult probe(ProbeRequest req);

  default ProviderAvailability availability(UUID providerConfigId) {
    return new ProviderAvailability(true, false, null);
  }

  record ProviderAvailability(boolean available, boolean quotaExhausted, Instant retryAt) {}

  record ModelRequest(
      UUID environmentId,
      UUID providerConfigId,
      List<Message> messages,
      List<AgentTool.ToolSpec> toolSpecs) {
    public ModelRequest {
      messages = messages == null ? List.of() : List.copyOf(messages);
      toolSpecs = toolSpecs == null ? List.of() : List.copyOf(toolSpecs);
    }
  }

  record Message(
      String role,
      String content,
      List<ToolCallRequest> toolCalls,
      String toolCallId,
      String toolName) {
    public Message {
      toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
    }

    public Message(String role, String content) {
      this(role, content, List.of(), null, null);
    }

    public static Message assistant(String text, List<ToolCallRequest> calls) {
      return new Message("assistant", text, calls, null, null);
    }

    public static Message tool(String callId, String name, String json) {
      return new Message("tool", json, List.of(), callId, name);
    }
  }

  record ToolCallRequest(String callId, String name, Map<String, Object> args) {
    public ToolCallRequest {
      args = args == null ? Map.of() : Map.copyOf(args);
    }
  }

  record ModelTurn(
      String text,
      List<ToolCallRequest> toolCalls,
      int promptTokens,
      int completionTokens,
      long latencyMs,
      String provider,
      String model,
      int cachedTokens) {

    public ModelTurn(
        String text,
        List<ToolCallRequest> toolCalls,
        int promptTokens,
        int completionTokens,
        long latencyMs,
        String provider,
        String model) {
      this(text, toolCalls, promptTokens, completionTokens, latencyMs, provider, model, 0);
    }

    public ModelTurn {
      toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
    }

    public boolean hasToolCalls() {
      return !toolCalls.isEmpty();
    }
  }

  record ProbeRequest(
      String provider,
      String baseUrl,
      String model,
      String apiKey,
      int timeoutSeconds,
      double temperature) {}

  record ProbeResult(boolean success, long latencyMs, String errorCode, String errorMessage) {}

  class ModelException extends RuntimeException {
    public enum Kind {
      RATE_LIMIT,
      QUOTA_EXHAUSTED,
      AUTH,
      TIMEOUT,
      PROVIDER_5XX,
      CONTEXT_TOO_LONG,
      TOOL_ARGS_INVALID,
      MODEL_NOT_FOUND,
      UNKNOWN
    }

    private final Kind kind;
    private final long retryAfterMs;

    public ModelException(Kind kind, String message, Throwable cause) {
      this(kind, message, cause, 0L);
    }

    public ModelException(Kind kind, String message, Throwable cause, long retryAfterMs) {
      super(message, cause);
      this.kind = kind;
      this.retryAfterMs = retryAfterMs;
    }

    public Kind kind() {
      return kind;
    }

    public long retryAfterMs() {
      return retryAfterMs;
    }

    public boolean isTransient() {
      return kind == Kind.RATE_LIMIT || kind == Kind.TIMEOUT || kind == Kind.PROVIDER_5XX;
    }
  }
}
