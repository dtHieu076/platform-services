package com.reportplatform.core.infrastructure.jasper;

import com.reportplatform.core.infrastructure.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class JasperCompileService {

    private final StorageService storageService;

    /**
     * Tải tệp thiết kế JRXML từ MinIO/S3 về bộ nhớ và thực hiện biên dịch thành
     * JasperReport
     */
    public JasperReport compile(String fileStorageKey) {
        try {
            log.info("[JASPER] Tiến hành tải tệp thiết kế mẫu JRXML từ key: {}", fileStorageKey);
            // Tải mảng byte của tệp tin thiết kế từ kho lưu trữ S3
            byte[] jrxmlBytes = storageService.download(fileStorageKey);

            // Biên dịch thực tế sử dụng bộ sinh của thư viện JasperReports
            return JasperCompileManager.compileReport(new ByteArrayInputStream(jrxmlBytes));
        } catch (Exception e) {
            log.error("[JASPER] Biên dịch mẫu báo cáo thất bại cho key: {}", fileStorageKey, e);
            throw new RuntimeException("Biên dịch tệp tin JRXML thất bại: " + e.getMessage(), e);
        }
    }
}