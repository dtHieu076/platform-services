package com.reportplatform.core.template.interfaces.rest.dto.request;

import com.reportplatform.core.template.domain.model.OutputFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateTemplateMetadataRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @NotEmpty Set<OutputFormat> outputFormats
) {}
