package com.workflowplatform.core.identityaccess.user.application.query;

public record ListUsersQuery(int page, int pageSize, String search, java.util.UUID teamId, String status, String role) {}
