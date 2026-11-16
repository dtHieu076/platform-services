package com.workflowplatform.core.selfhealing.domain.agent.enums;

public enum StepType {
  LLM_REQUEST,
  MODEL_TURN,
  REASONING,
  TOOL_CALL,
  TOOL_RESULT,
  HUMAN_REQUEST,
  HUMAN_ANSWER,
  SYSTEM_NOTE,
  FINISH_ATTEMPT,
  FINISH_REJECTED,
  REPORT
}
