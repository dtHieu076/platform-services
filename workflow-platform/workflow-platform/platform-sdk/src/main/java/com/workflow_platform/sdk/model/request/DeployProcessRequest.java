package com.workflow_platform.sdk.model.request;

import lombok.Builder;
import lombok.Value;
import java.util.List;

@Value
@Builder
public class DeployProcessRequest {
    String name;
    String description;
    String ownerTeamId;
    List<String> tags;
    String deploySource;
}
