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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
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
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import com.reportplatform.core.template.dto.TemplateParameterDto;
import java.util.ArrayList;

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
        List<String> formats = (outputFormatsSupported == null || outputFormatsSupported.length == 0)
                ? List.of("PDF")
                : Arrays.asList(outputFormatsSupported);

        // 1. Lấy tên tệp tin gốc từ MultipartFile
        String originalFileName = file.getOriginalFilename();
        if (originalFileName == null || originalFileName.isBlank()) {
            originalFileName = "template.jrxml";
        }
        // Loại bỏ các khoảng trắng thừa nếu có để chuẩn hóa tên file lưu trữ
        originalFileName = originalFileName.trim().replaceAll("\\s+", "_");

        // 2. Thiết lập cấu trúc đường dẫn mới: đưa UUID làm thư mục con, giữ lại tên
        // gốc ở cuối
        String storagePath = "templates/" + tenantId.toString() + "/" + UUID.randomUUID().toString() + "/"
                + originalFileName;
        storageService.upload(bytes, storagePath);

        ReportTemplateEntity template = ReportTemplateEntity.builder()
                .tenant(tenant)
                .fileStorageKey(storagePath)
                .jrxmlChecksum(checksum)
                .outputFormatsSupported(formats) // Truyền List<String> đã quy đổi vào Entity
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

        // =========================================================================
        // ĐOẠN MÃ GHI LOG KIỂM TRA (DIAGNOSTIC LOGS - CÓ THỂ XOÁ SAU KHI XÁC MINH)
        // =========================================================================
        System.out.println("\n=======================================================");
        System.out.println("=== DIAGNOSTIC LOG FOR TEST-RENDER ===");
        System.out.println("1. Target Format (Yêu cầu xem trước): '" + targetFormat + "'");

        if (template.getOutputFormatsSupported() != null) {
            System.out.println(
                    "2. Kiểu Class của mảng định dạng: " + template.getOutputFormatsSupported().getClass().getName());
            System.out.println("3. Số lượng phần tử trong mảng: " + template.getOutputFormatsSupported().size());

            for (int i = 0; i < template.getOutputFormatsSupported().size(); i++) {
                Object item = template.getOutputFormatsSupported().get(i);
                System.out.println("   - Phần tử [" + i + "]: '" + item + "' (Kiểu Class: "
                        + (item != null ? item.getClass().getName() : "null") + ")");
            }

            // Kiểm tra thử hàm contains trực tiếp
            boolean testDirectContains = template.getOutputFormatsSupported().contains(targetFormat.toUpperCase());
            System.out
                    .println("4. Kết quả hàm contains(\"" + targetFormat.toUpperCase() + "\"): " + testDirectContains);
        } else {
            System.out.println("2. Mảng định dạng hỗ trợ bị NULL");
        }
        System.out.println("=======================================================\n");
        // =========================================================================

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
            Object compiled = jasperCompileService.compile(template.getFileStorageKey());
            Object filled = jasperFillService.fill(compiled, request.getSampleData());
            outputBytes = jasperExportService.export(filled, targetFormat);
        } catch (Exception e) {
            throw new BusinessException(
                    "TEMPL_006",
                    "Compilation or filling phase failed: " + e.getMessage(),
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        // Xác định Content-Type chuẩn cho trình duyệt hiển thị
        String contentType = "application/octet-stream";
        if ("PDF".equalsIgnoreCase(targetFormat)) {
            contentType = "application/pdf";
        } else if ("HTML".equalsIgnoreCase(targetFormat)) {
            contentType = "text/html";
        }

        String previewPath = "preview/" + templateId.toString() + "/" + UUID.randomUUID().toString() + "."
                + targetFormat.toLowerCase();

        storageService.uploadTemp(outputBytes, previewPath, contentType, 15);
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

    // 1. Viết Endpoint nghiệp vụ lấy tham số của 1 template cụ thể
    public List<TemplateParameterDto> getTemplateParameters(UUID templateId) {
        ReportTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new BusinessException(
                        "TEMPL_004",
                        "Report template not found: " + templateId,
                        HttpStatus.NOT_FOUND));

        // Tải file từ MinIO về bộ nhớ tạm dưới dạng bytes
        byte[] jrxmlBytes = storageService.download(template.getFileStorageKey());
        return extractParametersFromJrxml(jrxmlBytes);
    }

    // 2. Hàm phân tích XML bảo mật để trích xuất thẻ <parameter>
    private List<TemplateParameterDto> extractParametersFromJrxml(byte[] jrxmlBytes) {
        List<TemplateParameterDto> parameters = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Thiết lập cấu hình bảo mật chống lỗ hổng XXE (XML External Entity)
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(jrxmlBytes));
            doc.getDocumentElement().normalize();

            NodeList parameterNodes = doc.getElementsByTagName("parameter");
            for (int i = 0; i < parameterNodes.getLength(); i++) {
                Node node = parameterNodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    String name = element.getAttribute("name");
                    String className = element.getAttribute("class");

                    // Loại bỏ các tham số mặc định của thư viện JasperReports
                    if (name.startsWith("REPORT_") || name.equals("XML_DATA_DOCUMENT")
                            || name.equals("JSON_INPUT_STREAM")
                            || name.equals("net.sf.jasperreports.engine.JRDataSource")) {
                        continue;
                    }

                    if (className == null || className.isBlank()) {
                        className = "java.lang.String";
                    }

                    // Ánh xạ nhanh từ Java Class sang kiểu JSON chuẩn của API
                    String jsonType = "string";
                    if (className.contains("Integer") || className.contains("Long") || className.contains("Double")
                            || className.contains("BigDecimal")) {
                        jsonType = "number";
                    } else if (className.contains("Boolean")) {
                        jsonType = "boolean";
                    } else if (className.contains("Date") || className.contains("Timestamp")) {
                        jsonType = "date";
                    }

                    // Đọc mô tả nghiệp vụ nếu có thẻ <parameterDescription>
                    String description = "";
                    NodeList descNodes = element.getElementsByTagName("parameterDescription");
                    if (descNodes.getLength() > 0) {
                        description = descNodes.item(0).getTextContent().trim();
                    }

                    parameters.add(new TemplateParameterDto(name, className, jsonType, description));
                }
            }
        } catch (Exception e) {
            // Ghi nhận lỗi nhưng không để crash cả luồng nghiệp vụ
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
