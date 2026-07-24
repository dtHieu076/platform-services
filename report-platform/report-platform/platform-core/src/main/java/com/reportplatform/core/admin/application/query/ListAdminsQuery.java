package com.reportplatform.core.admin.application.query;

import com.reportplatform.core.admin.domain.model.AdminStatus;

public record ListAdminsQuery(String keyword, AdminStatus status, int page, int pageSize) {
    public ListAdminsQuery {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (pageSize <= 0 || pageSize > 200) throw new IllegalArgumentException("pageSize 0..200");
    }
}
