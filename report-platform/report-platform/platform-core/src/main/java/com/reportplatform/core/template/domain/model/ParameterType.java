package com.reportplatform.core.template.domain.model;

/**
 * Kiểu dữ liệu của tham số JRXML.
 * Map từ java class:
 *   String → STRING
 *   Integer/Long → INTEGER
 *   BigDecimal/Double/Float → DECIMAL
 *   java.util.Date/java.sql.Date → DATE
 *   java.sql.Timestamp/LocalDateTime → DATETIME
 *   Boolean → BOOLEAN
 *   khác → UNKNOWN
 */
public enum ParameterType {
    STRING,
    INTEGER,
    DECIMAL,
    DATE,
    DATETIME,
    BOOLEAN,
    UNKNOWN;

    public static ParameterType fromJavaClassName(String className) {
        if (className == null) return UNKNOWN;
        return switch (className) {
            case "java.lang.String" -> STRING;
            case "java.lang.Integer", "java.lang.Long", "java.lang.Short" -> INTEGER;
            case "java.math.BigDecimal", "java.lang.Double", "java.lang.Float" -> DECIMAL;
            case "java.util.Date", "java.sql.Date", "java.time.LocalDate" -> DATE;
            case "java.sql.Timestamp", "java.time.LocalDateTime", "java.time.Instant" -> DATETIME;
            case "java.lang.Boolean" -> BOOLEAN;
            default -> UNKNOWN;
        };
    }
}
