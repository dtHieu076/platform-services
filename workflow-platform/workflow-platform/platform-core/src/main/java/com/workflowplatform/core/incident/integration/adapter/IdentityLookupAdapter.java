package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.dto.response.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.service.IdentityLookupService;
import com.workflowplatform.core.incident.integration.IdentityLookupPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IdentityLookupAdapter implements IdentityLookupPort {

  private final IdentityLookupService lookup;

  @Override
  public String displayName(UUID actorId) {
    if (actorId == null) {
      return null;
    }
    return lookup.findById(actorId).map(IdentityResponse::displayName).orElse(null);
  }
}
