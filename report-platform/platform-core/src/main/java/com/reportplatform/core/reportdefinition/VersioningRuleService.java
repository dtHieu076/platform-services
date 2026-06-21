package com.reportplatform.core.reportdefinition;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VersioningRuleService {

    // private final ReportDefinitionVersionRepository versionRepository;

    /**
     * PRE-CONDITIONS:
     * - Previous version schema exists (may be null for first version)
     * - New schema is provided
     * - Version number is provided
     *
     * STEP 1: If no previous version, skip validation
     * STEP 2: Compare schema changes (field addition/removal/type change)
     * STEP 3: Validate version bump matches semantic rules
     *   - MAJOR: Breaking changes (field type change, required field removal)
     *   - MINOR: Non-breaking additions (optional field addition)
     * STEP 4: Throw if version bump doesn't match change type
     *
     * POST-CONDITIONS:
     * - Version number is validated against schema changes
     *
     * EXCEPTIONS:
     * - VERS_001: Version bump mismatch (400 MISMATCHED_VERSION_BUMP)
     */
    public void validateBump(ReportDefinitionVersionEntity previousVersion,
                              String newSchemaJson,
                              String newVersionNumber) {
        throw new UnsupportedOperationException("pending");
    }
}
