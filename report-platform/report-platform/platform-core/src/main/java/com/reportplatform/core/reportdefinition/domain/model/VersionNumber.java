package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

/**
 * VO version integer bắt đầu từ 1.
 * Tăng monotonic mỗi lần tạo version mới cho cùng 1 definition.
 */
public record VersionNumber(int value) implements ValueObject {

    public VersionNumber {
        if (value < 1) throw new IllegalArgumentException("VersionNumber must be >= 1, got " + value);
    }

    public static VersionNumber first() { return new VersionNumber(1); }
    public static VersionNumber of(int v) { return new VersionNumber(v); }

    public VersionNumber next() { return new VersionNumber(value + 1); }

    @Override public String toString() { return "v" + value; }
}
