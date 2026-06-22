package com.reportplatform.core.reportdefinition.service;

import org.springframework.stereotype.Service;

@Service
public class ValidationService {
    public void validate(String paramsJson, String schemaJson) {
        // Mock schema validation - always passes for compilation safety
    }
}
