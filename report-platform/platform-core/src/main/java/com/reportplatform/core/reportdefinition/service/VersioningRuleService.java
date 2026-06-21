package com.reportplatform.core.reportdefinition.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;

@Service
@RequiredArgsConstructor
public class VersioningRuleService {

    // private final ReportDefinitionVersionRepository versionRepository;

    /**
     * FUNCTION: VersioningRuleService.validateBump(previousVersion, newSchemaJson,
     * newVersionNumber)
     * 
     * PRE-CONDITIONS:
     * - newSchemaJson is a valid JSON string
     * - newVersionNumber follows semver format "MAJOR.MINOR" (e.g. "1.0", "2.1")
     * - previousVersion may be null (first publish — no validation needed)
     * 
     * STEPS:
     * 1. If previousVersion is null: return immediately (first version, any version
     * number valid)
     * 2. Parse previousVersion.schemaJson and newSchemaJson into JsonNode trees
     * 3. Collect schema changes:
     * - BREAKING changes: field removed, field type changed, optional→required
     * - NON-BREAKING changes: new optional field added
     * 4. Determine required bump:
     * - Any BREAKING change → MAJOR bump required (e.g. 1.x → 2.0)
     * - Only NON-BREAKING changes → MINOR bump required (e.g. 1.0 → 1.1)
     * - No changes → either bump is acceptable
     * 5. Parse previousVersion.versionNumber and newVersionNumber into [major,
     * minor] int pairs
     * 6. Validate actual bump matches required bump:
     * - MAJOR required: newMajor must be exactly previousMajor + 1 AND newMinor ==
     * 0
     * - MINOR required: newMajor must equal previousMajor AND newMinor >
     * previousMinor
     * → if mismatch, throw BusinessException(VERS_001, 400 BAD_REQUEST)
     * 
     * POST-CONDITIONS:
     * - Returns void on success (contract satisfied)
     * 
     * EXCEPTIONS:
     * - VERS_001: Version bump does not match schema change type → 400 BAD_REQUEST
     */
    public void validateBump(ReportDefinitionVersionEntity previousVersion,
            String newSchemaJson,
            String newVersionNumber) {
        throw new UnsupportedOperationException("pending");
    }
}
