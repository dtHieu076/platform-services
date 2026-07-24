package com.reportplatform.core.template.interfaces.rest.dto.request;

import com.reportplatform.core.template.domain.model.OutputFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

/**
 * Phần metadata gửi kèm multipart. Content file gửi qua field {@code file}
 * (RequestPart) — không nằm trong DTO này.
 */
public record UploadTemplateMetadataRequest(
        @NotNull UUID tenantId,
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9_-]{2,63}$") String templateCode,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @NotEmpty Set<OutputFormat> outputFormats
) {}
