package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

/**
 * Số version integer, bắt đầu từ 1, tăng monotonic cho mỗi lần upload version
 * mới của cùng 1 template (US-007 S4). Mirror mẫu VersionNumber của ReportDefinition.
 */
public record TemplateVersionNumber(int value) implements ValueObject {
    public TemplateVersionNumber {
        if (value < 1) throw new IllegalArgumentException("TemplateVersionNumber must be >= 1, got " + value);
    }
    public static TemplateVersionNumber first() { return new TemplateVersionNumber(1); }
    public static TemplateVersionNumber of(int v) { return new TemplateVersionNumber(v); }
    public TemplateVersionNumber next() { return new TemplateVersionNumber(value + 1); }
    @Override public String toString() { return "v" + value; }
}
