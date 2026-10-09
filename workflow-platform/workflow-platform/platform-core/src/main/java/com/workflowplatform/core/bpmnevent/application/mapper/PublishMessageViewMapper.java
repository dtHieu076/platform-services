package com.workflowplatform.core.bpmnevent.application.mapper;

import com.workflowplatform.core.bpmnevent.application.view.PublishMessageView;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public final class PublishMessageViewMapper {
  public PublishMessageView toView(String messageId, Instant publishedAt) {
    return new PublishMessageView(messageId, publishedAt);
  }
}
