package com.reportplatform.core.reportdefinition.interfaces.rest;

import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.reportdefinition.application.command.AnalyzeDefinitionVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.command.AnalyzeFieldImpactCommand;
import com.reportplatform.core.reportdefinition.application.command.AnalyzeTemplateVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeDefinitionVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeFieldImpactUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.AnalyzeTemplateVersionImpactUseCase;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.DefinitionVersionImpactResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.FieldImpactResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.TemplateVersionImpactResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.mapper.ImpactRestMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** US-044 — Impact Analysis (EP-002). Read-only. */
@RestController
@RequestMapping("/api/v1/admin/impact")
class ImpactAdminController {

    private final AnalyzeDefinitionVersionImpactUseCase definitionVersionImpact;
    private final AnalyzeTemplateVersionImpactUseCase templateVersionImpact;
    private final AnalyzeFieldImpactUseCase fieldImpact;

    ImpactAdminController(AnalyzeDefinitionVersionImpactUseCase definitionVersionImpact,
                          AnalyzeTemplateVersionImpactUseCase templateVersionImpact,
                          AnalyzeFieldImpactUseCase fieldImpact) {
        this.definitionVersionImpact = definitionVersionImpact;
        this.templateVersionImpact = templateVersionImpact;
        this.fieldImpact = fieldImpact;
    }

    /** US-044 S1/S4/S5. */
    @GetMapping("/definitions/{definitionId}/versions/{versionId}")
    ResponseEntity<ApiResponse<DefinitionVersionImpactResponse>> definitionVersion(
            @PathVariable UUID definitionId, @PathVariable UUID versionId) {
        var v = definitionVersionImpact.execute(
                new AnalyzeDefinitionVersionImpactCommand(definitionId, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ImpactRestMapper.toResponse(v)));
    }

    /** US-044 S2 (schema-level ở Lượt 3). */
    @GetMapping("/definitions/{definitionId}/versions/{versionId}/fields/{fieldName}")
    ResponseEntity<ApiResponse<FieldImpactResponse>> field(
            @PathVariable UUID definitionId, @PathVariable UUID versionId,
            @PathVariable String fieldName) {
        var v = fieldImpact.execute(new AnalyzeFieldImpactCommand(definitionId, versionId, fieldName));
        return ResponseEntity.ok(ApiResponse.ok(ImpactRestMapper.toResponse(v)));
    }

    /** US-044 S3 (#3 theo template version). */
    @GetMapping("/templates/{templateId}/versions/{versionNumber}")
    ResponseEntity<ApiResponse<TemplateVersionImpactResponse>> templateVersion(
            @PathVariable UUID templateId, @PathVariable int versionNumber) {
        var v = templateVersionImpact.execute(
                new AnalyzeTemplateVersionImpactCommand(templateId, versionNumber));
        return ResponseEntity.ok(ApiResponse.ok(ImpactRestMapper.toResponse(v)));
    }
}
