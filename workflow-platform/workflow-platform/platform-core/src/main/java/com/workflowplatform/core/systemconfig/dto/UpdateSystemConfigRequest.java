package com.workflowplatform.core.systemconfig.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSystemConfigRequest {
    private String group; // infrastructure | engine | security | communication
    private List<ConfigItem> configs;
    private String reason;
    private Boolean testConnectionBeforeSave;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConfigItem {
        private String key;
        private String value;
    }
}
