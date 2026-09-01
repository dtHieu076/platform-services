package com.workflowplatform.core.usertask.interfaces.rest.response;

import java.util.List;

public record UserTaskPageResponse(List<UserTaskListItemResponse> items, long totalItems, int page, int pageSize) {
}
