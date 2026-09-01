package com.workflowplatform.core.identityaccess.user.application.view;

public record UserPageView(java.util.List<UserView> items, long totalItems, int page, int pageSize) {}
