package com.reportplatform.core.infrastructure.jasper;

import org.springframework.stereotype.Component;

@Component
public class JasperFillService {
    public Object fill(Object compiledReport, Object sampleData) {
        // Dummy fill execution
        return new Object();
    }
}
