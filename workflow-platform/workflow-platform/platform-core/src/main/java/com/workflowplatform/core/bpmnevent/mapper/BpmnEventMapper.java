package com.workflowplatform.core.bpmnevent.mapper;

import com.workflowplatform.core.bpmnevent.dto.response.BroadcastSignalResponse;
import com.workflowplatform.core.bpmnevent.dto.response.PublishMessageResponse;
import java.time.Instant;

public final class BpmnEventMapper {

  private BpmnEventMapper() {}

  public static PublishMessageResponse toPublishResponse(String messageId, Instant publishedAt) {
    return new PublishMessageResponse(messageId, publishedAt);
  }

  public static BroadcastSignalResponse toBroadcastResponse(Instant broadcastedAt) {
    return new BroadcastSignalResponse(broadcastedAt);
  }
}
