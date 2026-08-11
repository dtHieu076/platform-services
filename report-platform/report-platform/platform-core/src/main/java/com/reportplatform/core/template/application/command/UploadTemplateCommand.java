package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.OutputFormat;
import java.util.Set;
import java.util.UUID;

/**
 * Upload template. Nếu (tenant, templateCode) chưa tồn tại -> tạo template + version 1 (DRAFT).
 * Nếu đã tồn tại -> thêm version mới (US-007 S4).
 * {@code forceOnDuplicateContent=true} bỏ qua cảnh báo trùng checksum (US-007 S8).
 */
public record UploadTemplateCommand(
        UUID tenantId,
        String templateCode,
        String name,
        String description,
        Set<OutputFormat> outputFormats,
        byte[] jrxmlContent,
        boolean forceOnDuplicateContent
) {
    public UploadTemplateCommand {
        if (jrxmlContent == null || jrxmlContent.length == 0) {
            throw new IllegalArgumentException("jrxmlContent must not be empty");
        }
    }
}
