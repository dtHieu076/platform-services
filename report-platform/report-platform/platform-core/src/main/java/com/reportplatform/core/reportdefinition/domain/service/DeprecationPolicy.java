package com.reportplatform.core.reportdefinition.domain.service;

import com.reportplatform.core.reportdefinition.domain.exception.DeprecationWindowNotMetException;
import com.reportplatform.core.reportdefinition.domain.exception.FieldNotDeprecatedException;
import com.reportplatform.core.reportdefinition.domain.model.ParameterBinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Domain Service (§14 — thuần policy, stateless, không port) cho US-012.
 *
 * <p>Đếm "2 version" theo SỐ LẦN PHÁT HÀNH: VersionNumber là số nguyên, mỗi version mới = +1,
 * nên minor lẫn major đều tính 1 bước như nhau (S6). Cửa sổ deprecation:
 * {@code newVersionNumber - deprecatedSinceVersion >= 2}.
 */
public final class DeprecationPolicy {

    public static final int MIN_DEPRECATION_WINDOW = 2;

    private DeprecationPolicy() {}

    /**
     * Carry-forward: field trong {@code newBindings} trùng tên với field đã deprecated ở
     * {@code referenceBindings} sẽ được GIỮ mốc deprecatedSinceVersion (không mất qua version).
     */
    public static List<ParameterBinding> carryForwardDeprecation(List<ParameterBinding> newBindings,
                                                                 List<ParameterBinding> referenceBindings) {
        Map<String, Integer> depByName = new HashMap<>();
        for (ParameterBinding r : referenceBindings) {
            if (r.isDeprecated()) depByName.put(r.jrxmlParamName(), r.deprecatedSinceVersion());
        }
        List<ParameterBinding> out = new ArrayList<>(newBindings.size());
        for (ParameterBinding b : newBindings) {
            Integer since = depByName.get(b.jrxmlParamName());
            out.add(since == null ? b : b.withDeprecatedSince(since));
        }
        return out;
    }

    /**
     * S4/S5: field bị BỎ ở version mới (có trong reference, không có trong new) phải:
     *   - đã deprecated (deprecatedSinceVersion != null), else {@link FieldNotDeprecatedException};
     *   - đủ cửa sổ {@code newVersionNumber - deprecatedSinceVersion >= 2}, else
     *     {@link DeprecationWindowNotMetException}.
     */
    public static void assertRemovable(List<ParameterBinding> newBindings,
                                       List<ParameterBinding> referenceBindings,
                                       int newVersionNumber) {
        Set<String> newNames = new HashSet<>();
        for (ParameterBinding b : newBindings) newNames.add(b.jrxmlParamName());
        for (ParameterBinding r : referenceBindings) {
            if (newNames.contains(r.jrxmlParamName())) continue;   // vẫn còn -> bỏ qua
            if (!r.isDeprecated()) {
                throw new FieldNotDeprecatedException(r.jrxmlParamName());
            }
            int steps = newVersionNumber - r.deprecatedSinceVersion();
            if (steps < MIN_DEPRECATION_WINDOW) {
                throw new DeprecationWindowNotMetException(
                        r.jrxmlParamName(), r.deprecatedSinceVersion(), newVersionNumber);
            }
        }
    }
}
