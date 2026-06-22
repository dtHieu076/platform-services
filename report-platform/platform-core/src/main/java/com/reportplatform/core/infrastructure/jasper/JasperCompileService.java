package com.reportplatform.core.infrastructure.jasper;

import org.springframework.stereotype.Component;

@Component
public class JasperCompileService {
    public Object compile(String fileStorageKey) {
        // Dummy compile return to satisfy template testing compilation flow
        return new Object();
    }
}
