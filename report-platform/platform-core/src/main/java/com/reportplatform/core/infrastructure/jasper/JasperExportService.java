package com.reportplatform.core.infrastructure.jasper;

import org.springframework.stereotype.Component;

@Component
public class JasperExportService {
    public byte[] export(Object filledReport, String format) {
        // Dummy output bytes generator
        return new byte[0];
    }
}
