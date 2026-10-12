package com.workflowplatform.core.processinstance.integration.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceModificationPort;

@Component
@RequiredArgsConstructor
public class ZeebeProcessInstanceModificationAdapter
    implements ZeebeProcessInstanceModificationPort {

  @Override
  public void moveToken(
      Long zeebeProcessInstanceKey,
      Long fromElementInstanceKey,
      String toElementId,
      boolean cancelCurrentToken) {
    // Code cũ giữ nguyên — chưa implement moveToken thật
  }
}
