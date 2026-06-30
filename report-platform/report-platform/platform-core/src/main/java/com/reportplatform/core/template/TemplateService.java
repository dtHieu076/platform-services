package com.reportplatform.core.template;

import com.reportplatform.core.auditlog.AuditLogEntity;
import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.jasper.JasperCompileService;
import com.reportplatform.core.infrastructure.jasper.JasperExportService;
import com.reportplatform.core.infrastructure.jasper.JasperFillService;
import com.reportplatform.core.infrastructure.storage.StorageService;
import com.reportplatform.core.template.dto.TemplateParameterDto;
import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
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
        // Step 1: Verify tenant existence
        TenantEntity tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_001",
                        "Tenant not found: " + tenantId,
                        HttpStatus.NOT_FOUND));

        // Step 2: Check input file
        if (file.isEmpty()) {
            throw new BusinessException(
                    "TEMPL_002",
                    "Uploaded JRXML template file is empty",
                    HttpStatus.BAD_REQUEST);
        }

        // Step 3: Parse well-formed XML
        byte[] bytes;
        try {
            bytes = file.getBytes();
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_002",
                    "Cấu trúc XML của tệp JRXML không hợp lệ: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        // Step 4: Execute in-memory compile validation
        try {
            net.sf.jasperreports.engine.JasperCompileManager.compileReport(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_009",
                    "Tệp JRXML lỗi cấu trúc JasperReports: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST);
        }

        // Step 5: Compute hash checksum
        String checksum;
        try {
            byte[] hashBytes = MessageDigest.getInstance("SHA-256").digest(bytes);
            checksum = HexFormat.of().formatHex(hashBytes);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 digest is unavailable", e);
        }

        // Step 6: Format and upload physical object
        List<String> formats = (outputFormatsSupported == null || outputFormatsSupported.length == 0)
                ? List.of("PDF")
                : Arrays.asList(outputFormatsSupported);

        String originalFileName = file.getOriginalFilename();
        if (originalFileName == null || originalFileName.isBlank()) {
            originalFileName = "template.jrxml";
        }
        originalFileName = originalFileName.trim().replaceAll("\\s+", "_");

        String storagePath = "templates/" + tenantId.toString() + "/" + UUID.randomUUID().toString() + "/"
                + originalFileName;

        storageService.upload(tenant.getS3Bucket(), bytes, storagePath, "application/octet-stream");

        // Step 7: Persist template metadata
        ReportTemplateEntity template = ReportTemplateEntity.builder()
                .tenant(tenant)
                .fileStorageKey(storagePath)
                .jrxmlChecksum(checksum)
                .outputFormatsSupported(formats)
                .build();
        template = templateRepository.save(template);

        // Step 8: Write Audit Log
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
        // Step 1: Retrieve template
        ReportTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_004",
                        "Report template not found: " + templateId,
                        HttpStatus.NOT_FOUND));

        // Step 2: Check output format support
        String targetFormat = request.getOutputFormat();
        if (targetFormat == null || targetFormat.isBlank()) {
            targetFormat = "PDF";
        }
        boolean isSupported = template.getOutputFormatsSupported() != null
                && template.getOutputFormatsSupported().contains(targetFormat.toUpperCase());
        if (!isSupported) {
            throw new BusinessException(
                    "TEMPL_008",
                    "Output format " + targetFormat + " is not supported by this template",
                    HttpStatus.BAD_REQUEST);
        }

        byte[] outputBytes;
        try {
            // Step 3: Compile and fill data
            Object compiled = jasperCompileService.compile(template.getFileStorageKey());
            Object filled = jasperFillService.fill(compiled, request.getSampleData());

            // Step 4: Export to destination format
            outputBytes = jasperExportService.export(filled, targetFormat);
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_006",
                    "Compilation or filling phase failed: " + e.getMessage(),
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        // Step 5: Upload preview artifact
        String contentType = "application/octet-stream";
        if ("PDF".equalsIgnoreCase(targetFormat)) {
            contentType = "application/pdf";
        } else if ("HTML".equalsIgnoreCase(targetFormat)) {
            contentType = "text/html";
        }

        String previewPath = "preview/" + templateId.toString() + "/" + UUID.randomUUID().toString() + "."
                + targetFormat.toLowerCase();
        String tenantBucket = template.getTenant().getS3Bucket();

        storageService.upload(tenantBucket, outputBytes, previewPath, contentType);

        // Step 6: Generate presigned link
        String previewUrl = storageService.generatePresignedUrl(tenantBucket, previewPath, 15);

        return TestRenderResponse.builder()
                .previewUrl(previewUrl)
                .expiresAt(Instant.now().plusSeconds(15 * 60))
                .build();
    }

    @Transactional(readOnly = true)
    public Page<TemplateResponse> getAllTemplates(UUID tenantId, Pageable pageable) {
        Page<ReportTemplateEntity> templatesPage;
        if (tenantId != null) {
            templatesPage = templateRepository.findAllByTenant_Id(tenantId, pageable);
        } else {
            templatesPage = templateRepository.findAll(pageable);
        }
        return templatesPage.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<TemplateParameterDto> getTemplateParameters(UUID templateId) {
        // Step 1: Retrieve template
        ReportTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_004",
                        "Report template not found: " + templateId,
                        HttpStatus.NOT_FOUND));

        // Step 2: Fetch JRXML template bytes
        byte[] jrxmlBytes = storageService.download(template.getTenant().getS3Bucket(), template.getFileStorageKey());

        // Step 3: Extract business parameters
        return extractParametersFromJrxml(jrxmlBytes);
    }

    @Transactional
    public void deleteTemplate(UUID templateId) {
        // Step 1: Retrieve template
        ReportTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_005",
                        "Report template not found: " + templateId,
                        HttpStatus.NOT_FOUND));

        // Step 2: Delete physical S3 object
        storageService.delete(template.getTenant().getS3Bucket(), template.getFileStorageKey());

        // Step 3: Delete database record
        templateRepository.deleteById(templateId);

        // Step 4: Write Audit Log
        auditLogService.recordSuccess(
                template.getTenant().getId(),
                AuditLogEntity.ActorType.ADMIN,
                null,
                "TEMPLATE_DELETED",
                "report_template",
                templateId);
    }

    private List<TemplateParameterDto> extractParametersFromJrxml(byte[] jrxmlBytes) {
        List<TemplateParameterDto> parameters = new ArrayList<>();
        try {
            // Step 1: Configure secure XML parser
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Thiết lập cấu hình bảo mật chống lỗ hổng XXE (XML External Entity)
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            // Step 2: Parse XML DOM and normalize
            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(jrxmlBytes));
            doc.getDocumentElement().normalize();

            // Step 3: Query parameter nodes
            NodeList parameterNodes = doc.getElementsByTagName("parameter");
            for (int i = 0; i < parameterNodes.getLength(); i++) {
                Node node = parameterNodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;

                    // Step 4: Iterate and extract element attributes
                    String name = element.getAttribute("name");
                    String className = element.getAttribute("class");

                    // Step 5: Filter out default system parameters
                    if (name.startsWith("REPORT_") || name.equals("XML_DATA_DOCUMENT")
                            || name.equals("JSON_INPUT_STREAM")
                            || name.equals("net.sf.jasperreports.engine.JRDataSource")) {
                        continue;
                    }

                    if (className == null || className.isBlank()) {
                        className = "java.lang.String";
                    }

                    // Step 6: Map Java classes to standard JSON types
                    String jsonType = "string";
                    if (className.contains("Integer") || className.contains("Long") || className.contains("Double")
                            || className.contains("BigDecimal")) {
                        jsonType = "number";
                    } else if (className.contains("Boolean")) {
                        jsonType = "boolean";
                    } else if (className.contains("Date") || className.contains("Timestamp")) {
                        jsonType = "date";
                    } else if (className.contains("Collection") || className.contains("List")
                            || className.contains("Set")) {
                        jsonType = "array";
                    }

                    // Step 7: Extract business descriptions
                    String description = "";
                    NodeList descNodes = element.getElementsByTagName("parameterDescription");
                    if (descNodes.getLength() > 0) {
                        description = descNodes.item(0).getTextContent().trim();
                    }

                    // Step 8: Construct and accumulate DTOs
                    parameters.add(new TemplateParameterDto(name, className, jsonType, description));
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi phân tích cú pháp tệp JRXML: " + e.getMessage());
        }
        return parameters;
    }

    private TemplateResponse toResponse(ReportTemplateEntity template) {
        return TemplateResponse.builder()
                .id(template.getId())
                .tenantId(template.getTenant().getId())
                .tenantCode(template.getTenant().getTenantCode())
                .fileStorageKey(template.getFileStorageKey())
                .jrxmlChecksum(template.getJrxmlChecksum())
                .outputFormatsSupported(template.getOutputFormatsSupported())
                .createdAt(template.getCreatedAt())
                .build();
    }
}