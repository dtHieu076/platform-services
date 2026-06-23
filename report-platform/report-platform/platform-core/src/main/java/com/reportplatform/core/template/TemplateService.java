package com.reportplatform.core.template;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.jasper.JasperCompileService;
import com.reportplatform.core.infrastructure.jasper.JasperExportService;
import com.reportplatform.core.infrastructure.jasper.JasperFillService;
import com.reportplatform.core.infrastructure.storage.StorageService;
import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TenantRepository tenantRepository;
    private final AuditLogService auditLogService;
    private final StorageService storageService;
    private final JasperCompileService jasperCompileService;
    private final JasperFillService jasperFillService;
    private final JasperExportService jasperExportService;

    @Transactional
    public TemplateResponse uploadTemplate(UUID tenantId, MultipartFile file, String[] outputFormatsSupported) {
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_001",
                        "Tenant not found: " + tenantId,
                        HttpStatus.NOT_FOUND));

        if (file.isEmpty()) {
            throw new BusinessException(
                    "TEMPL_002",
                    "Uploaded JRXML template file is empty",
                    HttpStatus.BAD_REQUEST);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
            // Validate XML is well-formed
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_002",
                    "Invalid XML structure for JRXML file: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        // Compute SHA-256 checksum
        String checksum;
        try {
            byte[] hashBytes = MessageDigest.getInstance("SHA-256").digest(bytes);
            checksum = HexFormat.of().formatHex(hashBytes);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 digest is unavailable", e);
        }

        // Standardize outputs to PDF if null
        String[] formats = (outputFormatsSupported == null || outputFormatsSupported.length == 0)
                ? new String[]{"PDF"}
                : outputFormatsSupported;

        String storagePath = "templates/" + tenantId.toString() + "/" + UUID.randomUUID().toString() + ".jrxml";
        storageService.upload(bytes, storagePath);

        ReportTemplateEntity template = ReportTemplateEntity.builder()
                .tenant(tenant)
                .fileStorageKey(storagePath)
                .jrxmlChecksum(checksum)
                .outputFormatsSupported(formats)
                .build();

        template = templateRepository.save(template);

        auditLogService.recordSuccess(
                tenant.getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "TEMPLATE_UPLOADED",
                "report_template",
                template.getId());

        return toResponse(template);
    }

    @Transactional
    public TestRenderResponse testRender(UUID templateId, TestRenderRequest request) {
        ReportTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_004",
                        "Report template not found: " + templateId,
                        HttpStatus.NOT_FOUND));

        String targetFormat = request.getOutputFormat();
        if (targetFormat == null || targetFormat.isBlank()) {
            targetFormat = "PDF";
        }

        boolean isSupported = Arrays.asList(template.getOutputFormatsSupported()).contains(targetFormat.toUpperCase());
        if (!isSupported) {
            throw new BusinessException(
                    "TEMPL_008",
                    "Output format " + targetFormat + " is not supported by this template",
                    HttpStatus.BAD_REQUEST);
        }

        byte[] outputBytes;
        try {
            Object compiled = jasperCompileService.compile(template.getFileStorageKey());
            Object filled = jasperFillService.fill(compiled, request.getSampleData());
            outputBytes = jasperExportService.export(filled, targetFormat);
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_006",
                    "Compilation or filling phase failed: " + e.getMessage(),
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        String previewPath = "preview/" + templateId.toString() + "/" + UUID.randomUUID().toString() + "." + targetFormat.toLowerCase();
        storageService.uploadTemp(outputBytes, previewPath, 15);
        String previewUrl = storageService.generatePresignedUrl(previewPath, 15);

        return TestRenderResponse.builder()
                .previewUrl(previewUrl)
                .expiresAt(Instant.now().plusSeconds(15 * 60))
                .build();
    }

    @Transactional(readOnly = true)
    public java.util.List<TemplateResponse> getAllTemplates() {
        return templateRepository.findAll().stream()
                .map(this::toResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    private TemplateResponse toResponse(ReportTemplateEntity template) {
        return TemplateResponse.builder()
                .id(template.getId())
                .tenantId(template.getTenant().getId())
                .jrxmlChecksum(template.getJrxmlChecksum())
                .outputFormatsSupported(template.getOutputFormatsSupported())
                .createdAt(template.getCreatedAt())
                .build();
    }
}
