package com.workflowplatform.core.processdefinition.dto.request;

import java.util.List;

public record UpdateMetadataRequest(String description, List<String> tags) {

  public UpdateMetadataRequest {
    tags = tags == null ? List.of() : List.copyOf(tags);
  }
}
