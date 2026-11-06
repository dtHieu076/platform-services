package com.workflowplatform.core.selfhealing.pipeline.triage.catalog;

import java.util.Objects;
import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;

public record CatalogMatchResult(ErrorCatalogEntryEntity entry, String matchedRule) {

    public CatalogMatchResult {
        Objects.requireNonNull(entry, "entry");
        matchedRule = matchedRule == null ? "" : matchedRule;
    }
}
