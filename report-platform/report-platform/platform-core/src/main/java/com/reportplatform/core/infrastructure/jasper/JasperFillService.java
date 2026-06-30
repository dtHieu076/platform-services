package com.reportplatform.core.infrastructure.jasper;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class JasperFillService {

    private final ObjectMapper objectMapper;

    /**
     * Nạp các tham số lọc động dạng JSON vào tệp báo cáo đã biên dịch
     */
    @SuppressWarnings("unchecked")
    public JasperPrint fill(Object compiledReport, Object sampleData) {
        try {
            log.info("[JASPER] Tiến hành nạp dữ liệu động vào bản vẽ đã biên dịch");
            JasperReport jasperReport = (JasperReport) compiledReport;

            // Chuyển đổi dữ liệu chuỗi JSON thô (paramsNode) sang Map tham số truyền vào
            // Jasper
            Map<String, Object> parameters = new HashMap<>();
            if (sampleData != null) {
                String jsonString = sampleData.toString();
                parameters = objectMapper.readValue(jsonString, Map.class);
            }

            // Do tệp mẫu thiết kế JRXML của bạn dùng tham số tĩnh trực tiếp (không kéo từ
            // DB)
            // ta sử dụng JREmptyDataSource() để nạp tượng trưng một bản ghi rỗng cho Detail
            // Band hoạt động
            return JasperFillManager.fillReport(jasperReport, parameters, new JREmptyDataSource());
        } catch (Exception e) {
            log.error("[JASPER] Nạp dữ liệu vào biểu mẫu thất bại", e);
            throw new RuntimeException("Nạp dữ liệu biểu mẫu thất bại: " + e.getMessage(), e);
        }
    }
}