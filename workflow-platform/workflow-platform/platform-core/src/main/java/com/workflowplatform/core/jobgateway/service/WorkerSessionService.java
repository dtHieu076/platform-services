package com.workflowplatform.core.jobgateway.service;

import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import java.util.List;
import org.springframework.web.socket.WebSocketSession;

public interface WorkerSessionService {

  /**
   * Xử lý đăng ký worker: validate, evaluate grants, tạo WorkerSession, persist best-effort. Trả về
   * outcome để handler gửi response tương ứng.
   */
  RegisterOutcome register(WebSocketSession ws, WsMessages.Register request);

  void onCapacity(String sessionId, int slots);

  void onHeartbeat(String sessionId, List<Long> activeJobKeys);

  void onJobFinished(String sessionId, long jobKey);

  void onSessionClosed(String sessionId);

  void closeAll(String reason);

  void onContextPullResponse(WsMessages.ContextPullResponse response);

  record RegisterOutcome(
      boolean success,
      WorkerSession session,
      List<String> grantedTopics,
      List<WsMessages.RejectedTopic> rejectedTopics,
      String failureReason,
      int closeCode) {

    public RegisterOutcome {
      grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
      rejectedTopics = rejectedTopics == null ? List.of() : List.copyOf(rejectedTopics);
    }

    public static RegisterOutcome success(
        WorkerSession session, List<String> granted, List<WsMessages.RejectedTopic> rejected) {
      return new RegisterOutcome(true, session, granted, rejected, null, 0);
    }

    public static RegisterOutcome failure(String reason, int closeCode) {
      return new RegisterOutcome(false, null, List.of(), List.of(), reason, closeCode);
    }
  }
}
