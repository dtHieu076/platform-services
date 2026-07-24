package com.reportplatform.core.platformconfig.application.query;

public record ListConfigsQuery(String keyPrefix, int page, int pageSize) {
    public ListConfigsQuery {
        if (page < 0) throw new IllegalArgumentException("page >= 0");
        if (pageSize <= 0 || pageSize > 500) throw new IllegalArgumentException("pageSize 0..500");
    }
}
