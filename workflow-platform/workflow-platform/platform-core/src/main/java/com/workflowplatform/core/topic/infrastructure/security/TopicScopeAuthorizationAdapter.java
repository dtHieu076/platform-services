package com.workflowplatform.core.topic.infrastructure.security;

import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.domain.policy.TopicReadScopePolicy;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class TopicScopeAuthorizationAdapter implements TopicScopeAuthorizationPort {
  private final TopicReadScopePolicy policy;

  @Override
  public void requireReadableTopicScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    policy.validateReadable(platformAdmin, scopedTeamIds);
  }

  @Override
  public void requireWritableTopicScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    policy.validateWritable(platformAdmin, scopedTeamIds);
  }
}
