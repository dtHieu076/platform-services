package com.reportplatform.core.shared.domain;

/**
 * Marker interface cho Value Object.
 *
 * <p>VO BẮT BUỘC:
 * <ul>
 *   <li>Immutable (dùng {@code record} hoặc {@code final class}).</li>
 *   <li>Self-validating trong constructor/factory.</li>
 *   <li>equals/hashCode theo giá trị (record tự làm; final class phải override).</li>
 *   <li>Không có identity — 2 VO cùng giá trị = bằng nhau.</li>
 * </ul>
 */
public interface ValueObject {
}
