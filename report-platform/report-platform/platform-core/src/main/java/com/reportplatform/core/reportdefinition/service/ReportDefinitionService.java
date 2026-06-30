package com.reportplatform.core.reportdefinition.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.provider.ProviderRepository;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.CreateReportVersionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionVersionResponse;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionEntity;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionRepository;
import com.reportplatform.core.reportdefinition.repository.ReportDefinitionVersionRepository;
import com.reportplatform.core.template.ReportTemplateEntity;
import com.reportplatform.core.template.TemplateRepository;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportDefinitionService {

        private final ReportDefinitionRepository reportDefinitionRepository;
        private final ReportDefinitionVersionRepository versionRepository;
        private final TemplateRepository templateRepository;
        private final ProviderRepository providerRepository;
        private final TenantRepository tenantRepository;
        private final VersioningRuleService versioningRuleService;
        private final AuditLogService auditLogService;
        private final ObjectMapper objectMapper = new ObjectMapper();

        @Transactional
        public ReportDefinitionResponse createReportDefinition(CreateReportDefinitionRequest request) {
                // Step 1: Verify tenant existence
                TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                                .orElseThrow(() -> new BusinessException("DEF_001",
                                                "Tenant not found: " + request.getTenantId(),
                                                HttpStatus.NOT_FOUND));

                // Step 2: Check for unique report code
                if (reportDefinitionRepository.existsByTenantIdAndReportCode(request.getTenantId(),
                                request.getReportCode())) {
                        throw new BusinessException("DEF_002", "Report code already exists: " + request.getReportCode(),
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Verify template existence
                ReportTemplateEntity template = templateRepository.findById(request.getTemplateId())
                                .orElseThrow(() -> new BusinessException("DEF_003",
                                                "Template not found: " + request.getTemplateId(),
                                                HttpStatus.NOT_FOUND));

                // Step 4: Save ReportDefinitionEntity
                ReportDefinitionEntity definition = ReportDefinitionEntity.builder()
                                .tenant(tenant)
                                .reportCode(request.getReportCode().trim())
                                .status(ReportDefinitionEntity.ReportDefinitionStatus.ACTIVE)
                                .build();
                definition = reportDefinitionRepository.save(definition);

                // Step 5: Save first DRAFT version
                String deliveryPrefJson = null;
                if (request.getDeliveryPreference() != null) {
                        try {
                                deliveryPrefJson = objectMapper.writeValueAsString(request.getDeliveryPreference());
                        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                                throw new BusinessException(
                                                "DEF_007",
                                                "Failed to serialize default delivery preference: " + e.getMessage(),
                                                HttpStatus.BAD_REQUEST);
                        }
                }

                ReportDefinitionVersionEntity version = ReportDefinitionVersionEntity.builder()
                                .reportDefinition(definition)
                                .versionNumber("1.0")
                                .schemaJson(request.getSchema().toString())
                                .template(template)
                                .channelDefault(request.getChannelDefault())
                                .templateComplexity(request.getTemplateComplexity())
                                .subReportCount(request.getSubReportCount() != null ? request.getSubReportCount() : 0)
                                .providerRegistration(request.getProviderRegistrationId() != null
                                                ? providerRepository
                                                                .getReferenceById(request.getProviderRegistrationId())
                                                : null)
                                .defaultOutputFormat(
                                                request.getDefaultOutputFormat() != null
                                                                ? request.getDefaultOutputFormat()
                                                                : "PDF")
                                .resultTtlSeconds(request.getResultTtlSeconds())
                                .status(ReportDefinitionVersionEntity.VersionStatus.DRAFT)
                                .deliveryPreference(deliveryPrefJson)
                                .build();
                version = versionRepository.save(version);

                // Step 6: Write Audit Log
                auditLogService.recordSuccess(
                                tenant.getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "REPORT_DEFINITION_CREATED",
                                "report_definition",
                                definition.getId());

                return toResponse(definition, version);
        }

        @Transactional
        public PublishVersionResponse publishVersion(UUID reportDefId, UUID versionId) {
                // Step 1: Retrieve version details
                ReportDefinitionVersionEntity version = versionRepository.findById(versionId)
                                .orElseThrow(() -> new BusinessException("DEF_004",
                                                "Report definition version not found",
                                                HttpStatus.NOT_FOUND));

                // Step 2: Validate definition context
                if (!version.getReportDefinition().getId().equals(reportDefId)) {
                        throw new BusinessException("DEF_004", "Report definition version mismatch context",
                                        HttpStatus.NOT_FOUND);
                }

                // Step 3: Verify draft status
                if (version.getStatus() != ReportDefinitionVersionEntity.VersionStatus.DRAFT) {
                        throw new BusinessException("DEF_005", "Only version drafts can be published",
                                        HttpStatus.CONFLICT);
                }

                // Step 4: Fetch previous active version
                Optional<ReportDefinitionVersionEntity> previousActiveOpt = versionRepository
                                .findActiveByDefinitionId(reportDefId);
                ReportDefinitionVersionEntity previousActive = previousActiveOpt.orElse(null);

                // Step 5: Validate version compatibility (SemVer)
                try {
                        versioningRuleService.validateBump(previousActive, version.getSchemaJson(),
                                        version.getVersionNumber());
                } catch (BusinessException e) {
                        throw new BusinessException("DEF_006",
                                        "Versioning SemVer validation mismatch: " + e.getMessage(),
                                        HttpStatus.BAD_REQUEST);
                }

                // Step 6: Deprecate older version if exists
                if (previousActive != null) {
                        previousActive.setStatus(ReportDefinitionVersionEntity.VersionStatus.DEPRECATED);
                        versionRepository.save(previousActive);
                }

                // Step 7: Activate current version and link to parent definition
                version.setStatus(ReportDefinitionVersionEntity.VersionStatus.ACTIVE);
                version.setPublishedAt(Instant.now());
                versionRepository.save(version);

                ReportDefinitionEntity definition = version.getReportDefinition();
                definition.setCurrentActiveVersionId(version.getId());
                reportDefinitionRepository.save(definition);

                // Step 8: Write Audit Log and construct response
                auditLogService.recordSuccess(
                                definition.getTenant().getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "REPORT_VERSION_PUBLISHED",
                                "report_definition_version",
                                version.getId());

                return PublishVersionResponse.builder()
                                .version(toVersionResponse(version))
                                .previousVersionId(previousActive != null ? previousActive.getId() : null)
                                .build();
        }

        @Transactional(readOnly = true)
        public List<ReportDefinitionResponse> getAllReportDefinitions() {
                return reportDefinitionRepository.findAll().stream()
                                .map(this::toResponseSimple)
                                .collect(Collectors.toList());
        }

        @Transactional(readOnly = true)
        public List<ReportDefinitionVersionResponse> getVersionsByDefinitionId(UUID definitionId) {
                return versionRepository.findByReportDefinitionId(definitionId).stream()
                                .map(this::toVersionResponse)
                                .collect(Collectors.toList());
        }

        @Transactional
        public ReportDefinitionVersionResponse createDraftVersion(UUID reportDefId,
                        CreateReportVersionRequest request) {
                // Step 1: Retrieve Report Definition
                ReportDefinitionEntity definition = reportDefinitionRepository.findById(reportDefId)
                                .orElseThrow(() -> new BusinessException("DEF_008",
                                                "Report definition not found: " + reportDefId, HttpStatus.NOT_FOUND));

                // Step 2: Validate unique version number
                if (versionRepository.existsByReportDefinitionIdAndVersionNumber(reportDefId,
                                request.getVersionNumber().trim())) {
                        throw new BusinessException("DEF_009",
                                        "Version number " + request.getVersionNumber()
                                                        + " already exists for this report definition",
                                        HttpStatus.CONFLICT);
                }

                // Step 3: Verify template existence
                ReportTemplateEntity template = templateRepository.findById(request.getTemplateId())
                                .orElseThrow(() -> new BusinessException("DEF_003",
                                                "Template not found: " + request.getTemplateId(),
                                                HttpStatus.NOT_FOUND));

                // Step 4: Serialize metadata configuration
                String deliveryPrefJson = null;
                if (request.getDeliveryPreference() != null) {
                        try {
                                deliveryPrefJson = objectMapper.writeValueAsString(request.getDeliveryPreference());
                        } catch (Exception e) {
                                throw new BusinessException("DEF_007",
                                                "Failed to serialize delivery preference: " + e.getMessage(),
                                                HttpStatus.BAD_REQUEST);
                        }
                }

                String deliveryPipelineJson = null;
                if (request.getDeliveryPipeline() != null) {
                        deliveryPipelineJson = request.getDeliveryPipeline().toString();
                }

                // Step 5: Persist draft version
                ReportDefinitionVersionEntity version = ReportDefinitionVersionEntity.builder()
                                .reportDefinition(definition)
                                .versionNumber(request.getVersionNumber().trim())
                                .schemaJson(request.getSchema().toString())
                                .template(template)
                                .channelDefault(request.getChannelDefault())
                                .templateComplexity(request.getTemplateComplexity())
                                .subReportCount(request.getSubReportCount() != null ? request.getSubReportCount() : 0)
                                .providerRegistration(request.getProviderRegistrationId() != null
                                                ? providerRepository
                                                                .getReferenceById(request.getProviderRegistrationId())
                                                : null)
                                .defaultOutputFormat(request.getDefaultOutputFormat() != null
                                                ? request.getDefaultOutputFormat()
                                                : "PDF")
                                .resultTtlSeconds(request.getResultTtlSeconds())
                                .status(ReportDefinitionVersionEntity.VersionStatus.DRAFT)
                                .deliveryPreference(deliveryPrefJson)
                                .deliveryPipeline(deliveryPipelineJson)
                                .build();
                version = versionRepository.save(version);

                // Step 6: Write Audit Log
                auditLogService.recordSuccess(
                                definition.getTenant().getId(),
                                AuditLogEntity.ActorType.ADMIN,
                                null,
                                "REPORT_VERSION_DRAFT_CREATED",
                                "report_definition_version",
                                version.getId());

                return toVersionResponse(version);
        }

        private ReportDefinitionResponse toResponse(ReportDefinitionEntity definition,
                        ReportDefinitionVersionEntity version) {
                return ReportDefinitionResponse.builder()
                                .id(definition.getId())
                                .tenantId(definition.getTenant().getId())
                                .tenantCode(definition.getTenant().getTenantCode())
                                .reportCode(definition.getReportCode())
                                .status(definition.getStatus())
                                .firstVersion(toVersionResponse(version))
                                .createdAt(definition.getCreatedAt())
                                .build();
        }

        private ReportDefinitionResponse toResponseSimple(ReportDefinitionEntity definition) {
                ReportDefinitionVersionEntity active = null;
                if (definition.getCurrentActiveVersionId() != null) {
                        active = versionRepository.findById(definition.getCurrentActiveVersionId()).orElse(null);
                }
                return ReportDefinitionResponse.builder()
                                .id(definition.getId())
                                .tenantId(definition.getTenant().getId())
                                .tenantCode(definition.getTenant().getTenantCode())
                                .reportCode(definition.getReportCode())
                                .status(definition.getStatus())
                                .firstVersion(active != null ? toVersionResponse(active) : null)
                                .createdAt(definition.getCreatedAt())
                                .build();
        }

        private ReportDefinitionVersionResponse toVersionResponse(ReportDefinitionVersionEntity version) {
                com.fasterxml.jackson.databind.JsonNode parsedSchema = null;
                try {
                        parsedSchema = objectMapper.readTree(version.getSchemaJson());
                } catch (Exception ignored) {
                }

                return ReportDefinitionVersionResponse.builder()
                                .id(version.getId())
                                .versionNumber(version.getVersionNumber())
                                .schemaJson(parsedSchema)
                                .templateId(version.getTemplate().getId())
                                .channelDefault(version.getChannelDefault())
                                .templateComplexity(version.getTemplateComplexity())
                                .subReportCount(version.getSubReportCount())
                                .providerRegistrationId(
                                                version.getProviderRegistration() != null
                                                                ? version.getProviderRegistration().getId()
                                                                : null)
                                .defaultOutputFormat(version.getDefaultOutputFormat())
                                .resultTtlSeconds(version.getResultTtlSeconds())
                                .status(version.getStatus())
                                .publishedAt(version.getPublishedAt())
                                .build();
        }
}