package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.List;

/** US-011 S8: supportedFormats vượt khả năng xuất của template. */
public class FormatExceedsTemplateException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_FORMAT_EXCEEDS_TEMPLATE";
    public FormatExceedsTemplateException(List<String> exceed, List<String> templateFormats) {
        super("Định dạng vượt khả năng template: " + exceed + " (template chỉ xuất: " + templateFormats + ")");
    }
    @Override public String errorCode() { return CODE; }
}
