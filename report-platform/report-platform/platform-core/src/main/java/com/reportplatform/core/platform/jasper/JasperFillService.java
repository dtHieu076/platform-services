package com.reportplatform.core.platform.jasper;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JsonDataSource;
import java.io.ByteArrayInputStream;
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
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public JasperPrint fill(Object compiledReport, Object sampleData) {
        try {
            log.info("[JASPER] Tiến hành nạp dữ liệu động vào bản vẽ đã biên dịch");
            JasperReport jasperReport = (JasperReport) compiledReport;

            Map<String, Object> parameters = new HashMap<>();

            if (sampleData == null) {
                return JasperFillManager.fillReport(jasperReport, parameters, new JREmptyDataSource());
            }

            String jsonString = sampleData.toString();

            // Try parse JSON and if it's an array or contains nested arrays use
            // JsonDataSource
            try {
                com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(jsonString);
                boolean useJsonDataSource = false;
                if (node.isArray()) {
                    useJsonDataSource = true;
                } else if (node.isObject()) {
                    // If any field is an array, it's likely the report expects collection data
                    for (com.fasterxml.jackson.databind.JsonNode child : node) {
                        if (child.isArray()) {
                            useJsonDataSource = true;
                            break;
                        }
                    }
                }

                if (useJsonDataSource) {
                    JsonDataSource ds = new JsonDataSource(new ByteArrayInputStream(jsonString.getBytes()));
                    return JasperFillManager.fillReport(jasperReport, parameters, ds);
                }

                // Fallback: map values to parameters
                parameters = objectMapper.readValue(jsonString, Map.class);
                return JasperFillManager.fillReport(jasperReport, parameters, new JREmptyDataSource());
            } catch (Exception ex) {
                // If parsing fails, fallback to empty datasource
                log.warn("[JASPER] Không thể phân tích JSON đầu vào, sử dụng JREmptyDataSource", ex);
                return JasperFillManager.fillReport(jasperReport, parameters, new JREmptyDataSource());
            }
        } catch (Exception e) {
            log.error("[JASPER] Nạp dữ liệu vào biểu mẫu thất bại", e);
            throw new RuntimeException("Nạp dữ liệu biểu mẫu thất bại: " + e.getMessage(), e);
        }
    }
}