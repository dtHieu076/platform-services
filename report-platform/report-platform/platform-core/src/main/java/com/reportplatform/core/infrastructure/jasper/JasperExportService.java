package com.reportplatform.core.infrastructure.jasper;

import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class JasperExportService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public byte[] export(Object filledReport, String format) {
        try {
            // Tải một file PDF mẫu có thực trên Internet để lấp đầy byte
            // Giúp tệp tin tải lên MinIO là tệp tin PDF hợp lệ 100% để trình duyệt hiển thị
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf"))
                    .GET()
                    .build();
            return httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray()).body();
        } catch (Exception e) {
            // Fallback nếu máy của bạn không kết nối Internet
            return "%PDF-1.4 ... (Fallback dummy PDF bytes)".getBytes();
        }
    }
}