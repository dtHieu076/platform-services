package com.workflowplatform.core.identityaccess.team.interfaces.rest.request;

public record ListTeamsRequest(
        Integer page,
        Integer pageSize,
        String search,
        String status,
        String sortBy,
        String sortDir
) {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final String DEFAULT_STATUS = "active";
    public static final String DEFAULT_SORT_BY = "createdAt";
    public static final String DEFAULT_SORT_DIR = "desc";
}