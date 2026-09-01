package com.workflowplatform.core.systemconfig.interfaces.rest.request;

import java.util.List;

public record UpdateSystemConfigRequest(String group, List<Item> configs, String reason, Boolean testConnectionBeforeSave) {
    public record Item(String key, String value) {
    }
}
