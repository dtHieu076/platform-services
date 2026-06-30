package com.reportplatform.core.infrastructure.jasper;

import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Files;

@Slf4j
@Component
public class JasperExportService {

    /**
     * Xuất tệp tin báo cáo hoàn chỉnh ra định dạng byte[] đích
     */
    public byte[] export(Object filledReport, String format) {
        try {
            log.info("[JASPER] Xuất bản báo cáo ra định dạng đích: {}", format);
            JasperPrint jasperPrint = (JasperPrint) filledReport;

            if ("PDF".equalsIgnoreCase(format)) {
                return JasperExportManager.exportReportToPdf(jasperPrint);
            } else {
                // KỸ THUẬT SENIOR: Sử dụng tệp tạm để sinh byte xuất bản HTML ổn định ở mọi
                // phiên bản Jasper
                File tempFile = File.createTempFile("jasper_html_", ".html");

                // Xuất bản ra tệp tạm vật lý
                JasperExportManager.exportReportToHtmlFile(jasperPrint, tempFile.getAbsolutePath());

                // Đọc toàn bộ byte dữ liệu từ tệp tạm
                byte[] bytes = Files.readAllBytes(tempFile.toPath());

                // Chủ động xóa bỏ tệp tạm sau khi đã lấy xong dữ liệu
                if (tempFile.exists()) {
                    boolean deleted = tempFile.delete();
                    log.debug("[JASPER] Đã dọn dẹp tệp tạm HTML: {}", deleted);
                }
                return bytes;
            }
        } catch (Exception e) {
            log.error("[JASPER] Xuất bản báo cáo ra định dạng '{}' thất bại", format, e);
            throw new RuntimeException("Xuất bản tệp tin báo cáo thất bại: " + e.getMessage(), e);
        }
    }
}