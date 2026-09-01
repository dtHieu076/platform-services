package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

public record UserPageResponse(java.util.List<UserResponse> items, long totalItems, int page, int pageSize) {}
