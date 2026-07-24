package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.OutputFormat;

import java.util.Set;
import java.util.UUID;

/**
 * Upload template mới. Content JRXML dưới dạng byte array.
 * Controller nhận MultipartFile → getBytes() → truyền vào đây.
 */
public record UploadTemplateCommand(
        UUID tenantId,
        String templateCode,
        String name,
        String description,
        Set<OutputFormat> outputFormats,
        byte[] jrxmlContent
) {
    public UploadTemplateCommand {
        if (jrxmlContent == null || jrxmlContent.length == 0) {
            throw new IllegalArgumentException("jrxmlContent must not be empty");
        }
    }
}
