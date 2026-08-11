package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.domain.exception.FormatExceedsTemplateException;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** US-011 S8: supportedFormats (Definition) ⊆ khả năng xuất của template. */
final class FormatPolicy {
    private FormatPolicy() {}

    static void assertSubsetOfTemplate(Set<OutputFormat> supported, List<String> templateFormats) {
        if (supported == null || supported.isEmpty()) return;   // S7 đã chặn ở domain
        Set<String> tpl = new HashSet<>(templateFormats == null ? List.of() : templateFormats);
        List<String> exceed = supported.stream()
                .map(Enum::name)
                .filter(f -> !tpl.contains(f))
                .toList();
        if (!exceed.isEmpty()) {
            throw new FormatExceedsTemplateException(exceed,
                    templateFormats == null ? List.of() : templateFormats);
        }
    }
}
