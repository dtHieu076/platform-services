package com.workflowplatform.sdk.worker.stream;

import com.workflowplatform.sdk.transport.serialization.JsonMapper;

/** Thin wrapper quanh JsonMapper để serialize/deserialize. */
public final class WsMessageSerializer {

  public String serialize(Object message) {
    return JsonMapper.writeValueAsString(message);
  }

  public WsMessage.Incoming deserialize(String payload) {
    return JsonMapper.readValue(payload, WsMessage.Incoming.class);
  }
}
