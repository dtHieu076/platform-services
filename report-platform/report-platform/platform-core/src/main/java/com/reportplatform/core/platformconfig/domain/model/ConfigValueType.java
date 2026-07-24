package com.reportplatform.core.platformconfig.domain.model;

/**
 * Kiểu giá trị của config. Adapter tự parse.
 * Được lưu như 1 hint để UI hiển thị đúng widget.
 */
public enum ConfigValueType {
    STRING,
    INTEGER,
    LONG,
    DECIMAL,
    BOOLEAN,
    JSON
}
