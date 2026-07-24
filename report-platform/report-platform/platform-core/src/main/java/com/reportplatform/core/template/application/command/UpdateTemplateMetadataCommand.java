package com.reportplatform.core.template.application.command;

import com.reportplatform.core.template.domain.model.OutputFormat;

import java.util.Set;
import java.util.UUID;

public record UpdateTemplateMetadataCommand(
        UUID templateId, String name, String description, Set<OutputFormat> outputFormats
) {}
