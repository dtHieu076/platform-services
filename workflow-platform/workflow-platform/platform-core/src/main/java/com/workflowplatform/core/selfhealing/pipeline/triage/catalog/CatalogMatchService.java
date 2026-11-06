package com.workflowplatform.core.selfhealing.pipeline.triage.catalog;

import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.CatalogSuggestionStatus;
import com.workflowplatform.core.selfhealing.repository.ErrorCatalogEntryRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CatalogMatchService {

    private final ErrorCatalogEntryRepository repo;

    public Optional<CatalogMatchResult> match(FailureEntity failure) {
        if (failure == null || failure.getEnvironmentId() == null)
            return Optional.empty();
        List<ErrorCatalogEntryEntity> candidates = repo
                .findByEnvironmentIdAndEnabledTrueOrderBySeverityDesc(failure.getEnvironmentId());
        if (candidates.isEmpty())
            return Optional.empty();

        return candidates.stream()
                .filter(CatalogMatchService::notPendingSuggestion)
                .filter(e -> matchesPolicy(e, failure))
                .max(Comparator.comparingInt(CatalogMatchService::specificity)
                        .thenComparing(e -> e.getSeverity() == null ? 0 : e.getSeverity().ordinal()))
                .map(e -> new CatalogMatchResult(e, describeMatchedRule(e, failure)));
    }

    private static boolean notPendingSuggestion(ErrorCatalogEntryEntity e) {
        return e.getSuggestionStatus() == null
                || e.getSuggestionStatus() != CatalogSuggestionStatus.PENDING;
    }
    // ─────────────────────────────────────────────────────────────
    // Policy — AND các điều kiện trong match_conditions
    // ─────────────────────────────────────────────────────────────

    private static boolean matchesPolicy(ErrorCatalogEntryEntity entry, FailureEntity failure) {
        Map<String, Object> cond = entry.getMatchConditions();
        if (cond == null || cond.isEmpty())
            return false;

        String errorCode = failure.getErrorCode();
        String message = failure.getNormalizedMessage();
        String jobType = failure.getJobType();

        String expectedCode = stringOrNull(cond.get("errorCodeEquals"));
        if (expectedCode != null) {
            if (errorCode == null || !expectedCode.equalsIgnoreCase(errorCode))
                return false;
        }

        String contains = stringOrNull(cond.get("messageContains"));
        if (contains != null) {
            if (message == null || !message.toLowerCase().contains(contains.toLowerCase()))
                return false;
        }

        String regex = stringOrNull(cond.get("messageRegex"));
        if (regex != null) {
            if (message == null || !message.matches(regex))
                return false;
        }

        String expectedJobType = stringOrNull(cond.get("jobTypeEquals"));
        if (expectedJobType != null) {
            if (jobType == null || !expectedJobType.equalsIgnoreCase(jobType))
                return false;
        }

        return true;
    }

    // ─────────────────────────────────────────────────────────────
    // Specificity — thang điểm chọn entry khi nhiều entry cùng khớp
    // ─────────────────────────────────────────────────────────────

    private static int specificity(ErrorCatalogEntryEntity e) {
        int score = 0;
        if (e.getScopeProcessDefinitionId() != null)
            score += 100;
        if (e.getScopeJobType() != null && !e.getScopeJobType().isBlank())
            score += 10;
        return score;
    }

    private static String describeMatchedRule(ErrorCatalogEntryEntity entry, FailureEntity failure) {
        StringBuilder sb = new StringBuilder("entry:").append(entry.getCode());
        if (Objects.equals(entry.getScopeProcessDefinitionId(), failure.getProcessDefinitionId())) {
            sb.append(":pd-match");
        }
        if (entry.getScopeJobType() != null
                && entry.getScopeJobType().equalsIgnoreCase(failure.getJobType())) {
            sb.append(":jobtype-match");
        }
        return sb.toString();
    }

    private static String stringOrNull(Object v) {
        if (v == null)
            return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }
}
