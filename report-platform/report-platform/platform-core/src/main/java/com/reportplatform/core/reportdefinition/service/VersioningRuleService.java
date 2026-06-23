package com.reportplatform.core.reportdefinition.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class VersioningRuleService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void validateBump(ReportDefinitionVersionEntity previous, String newSchemaJson, String newVersionNumber) {
        if (previous == null) {
            return; // Fresh publish bypasses semver check
        }

        Map<String, SchemaFieldDto> prevFields = parseSchema(previous.getSchemaJson());
        Map<String, SchemaFieldDto> newFields = parseSchema(newSchemaJson);

        boolean isBreaking = false;
        boolean isNonBreaking = false;

        // 1. Detect removed fields or type alterations (Breaking)
        for (Map.Entry<String, SchemaFieldDto> prevEntry : prevFields.entrySet()) {
            String fieldName = prevEntry.getKey();
            SchemaFieldDto prevField = prevEntry.getValue();

            if (!newFields.containsKey(fieldName)) {
                isBreaking = true; // Field removed
                log.info("SemVer check: Field '{}' removed. This is a breaking change.", fieldName);
                break;
            }

            SchemaFieldDto newField = newFields.get(fieldName);
            if (!prevField.type.equalsIgnoreCase(newField.type)) {
                isBreaking = true; // Type modified
                log.info("SemVer check: Field '{}' type mutated from {} to {}. Breaking change.", fieldName, prevField.type, newField.type);
                break;
            }

            if (!prevField.required && newField.required) {
                isBreaking = true; // Optional field made required
                log.info("SemVer check: Optional field '{}' was made required. Breaking change.", fieldName);
                break;
            }
        }

        // 2. Detect added fields (Breaking if required, Non-breaking if optional)
        for (Map.Entry<String, SchemaFieldDto> newEntry : newFields.entrySet()) {
            String fieldName = newEntry.getKey();
            SchemaFieldDto newField = newEntry.getValue();

            if (!prevFields.containsKey(fieldName)) {
                if (newField.required) {
                    isBreaking = true; // New required field is breaking
                    log.info("SemVer check: New required field '{}' added. Breaking change.", fieldName);
                } else {
                    isNonBreaking = true; // New optional field is non-breaking
                    log.info("SemVer check: New optional field '{}' added. Non-breaking change.", fieldName);
                }
            }
        }

        // 3. Evaluate version numbers
        String[] prevParts = previous.getVersionNumber().split("\\.");
        String[] newParts = newVersionNumber.split("\\.");

        if (prevParts.length < 2 || newParts.length < 2) {
            throw new BusinessException(
                    "VERS_001",
                    "Invalid version format. Versions must follow MAJOR.MINOR format (e.g., 1.0)",
                    HttpStatus.BAD_REQUEST);
        }

        int prevMajor = Integer.parseInt(prevParts[0]);
        int prevMinor = Integer.parseInt(prevParts[1]);
        int newMajor = Integer.parseInt(newParts[0]);
        int newMinor = Integer.parseInt(newParts[1]);

        if (isBreaking) {
            // Require MAJOR bump: Major must increment by 1, Minor reset to 0
            if (newMajor != prevMajor + 1 || newMinor != 0) {
                throw new BusinessException(
                        "VERS_001",
                        "Breaking schema changes require a MAJOR bump. Expected " + (prevMajor + 1) + ".0, but got " + newVersionNumber,
                        HttpStatus.BAD_REQUEST);
            }
        } else if (isNonBreaking) {
            // Require MINOR bump: Major stays same, Minor must increase
            if (newMajor != prevMajor || newMinor <= prevMinor) {
                throw new BusinessException(
                        "VERS_001",
                        "Non-breaking schema additions require a MINOR bump. Expected " + prevMajor + "." + (prevMinor + 1) + " or higher, but got " + newVersionNumber,
                        HttpStatus.BAD_REQUEST);
            }
        }
    }

    private Map<String, SchemaFieldDto> parseSchema(String schemaJson) {
        Map<String, SchemaFieldDto> fieldMap = new HashMap<>();
        try {
            JsonNode root = objectMapper.readTree(schemaJson);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    String name = node.get("name").asText();
                    String type = node.get("type").asText();
                    boolean required = node.has("required") && node.get("required").asBoolean();
                    fieldMap.put(name, new SchemaFieldDto(name, type, required));
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse JSON Schema for versioning check", e);
        }
        return fieldMap;
    }

    private static class SchemaFieldDto {
        final String name;
        final String type;
        final boolean required;

        SchemaFieldDto(String name, String type, boolean required) {
            this.name = name;
            this.type = type;
            this.required = required;
        }
    }
}
