package com.reportplatform.core.reportdefinition.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.provider.ProviderRepository;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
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
                TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                                .orElseThrow(() -> new BusinessException("DEF_001",
                                                "Tenant not found: " + request.getTenantId(),
                                                HttpStatus.NOT_FOUND));

                if (reportDefinitionRepository.existsByTenantIdAndReportCode(request.getTenantId(),
                                request.getReportCode())) {
                        throw new BusinessException("DEF_002", "Report code already exists: " + request.getReportCode(),
                                        HttpStatus.CONFLICT);
                }

                ReportTemplateEntity template = templateRepository.findById(request.getTemplateId())
                                .orElseThrow(() -> new BusinessException("DEF_003",
                                                "Template not found: " + request.getTemplateId(),
                                                HttpStatus.NOT_FOUND));

                ReportDefinitionEntity definition = ReportDefinitionEntity.builder()
                                .tenant(tenant)
                                .reportCode(request.getReportCode().trim())
                                .status(ReportDefinitionEntity.ReportDefinitionStatus.ACTIVE)
                                .build();

                definition = reportDefinitionRepository.save(definition);

                // 1. Thực hiện tuần tự hóa cấu hình phân phối mặc định an toàn bằng khối
                // try-catch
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

                // 2. Nạp chuỗi JSON an toàn đã được xử lý vào khối Builder của thực thể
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
                                .deliveryPreference(deliveryPrefJson) // <--- Sử dụng biến an toàn đã xử lý ở trên
                                .build();

                version = versionRepository.save(version);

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
                ReportDefinitionVersionEntity version = versionRepository.findById(versionId)
                                .orElseThrow(() -> new BusinessException("DEF_004",
                                                "Report definition version not found",
                                                HttpStatus.NOT_FOUND));

                if (!version.getReportDefinition().getId().equals(reportDefId)) {
                        throw new BusinessException("DEF_004", "Report definition version mismatch context",
                                        HttpStatus.NOT_FOUND);
                }

                if (version.getStatus() != ReportDefinitionVersionEntity.VersionStatus.DRAFT) {
                        throw new BusinessException("DEF_005", "Only version drafts can be published",
                                        HttpStatus.CONFLICT);
                }

                Optional<ReportDefinitionVersionEntity> previousActiveOpt = versionRepository
                                .findActiveByDefinitionId(reportDefId);
                ReportDefinitionVersionEntity previousActive = previousActiveOpt.orElse(null);

                try {
                        versioningRuleService.validateBump(previousActive, version.getSchemaJson(),
                                        version.getVersionNumber());
                } catch (BusinessException e) {
                        throw new BusinessException("DEF_006",
                                        "Versioning SemVer validation mismatch: " + e.getMessage(),
                                        HttpStatus.BAD_REQUEST);
                }

                if (previousActive != null) {
                        previousActive.setStatus(ReportDefinitionVersionEntity.VersionStatus.DEPRECATED);
                        versionRepository.save(previousActive);
                }

                version.setStatus(ReportDefinitionVersionEntity.VersionStatus.ACTIVE);
                version.setPublishedAt(Instant.now());
                versionRepository.save(version);

                ReportDefinitionEntity definition = version.getReportDefinition();
                definition.setCurrentActiveVersionId(version.getId());
                reportDefinitionRepository.save(definition);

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

        // Phương thức 1: Ánh xạ đầy đủ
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

        // Phương thức 2: Ánh xạ rút gọn (sử dụng khi lấy danh sách)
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
