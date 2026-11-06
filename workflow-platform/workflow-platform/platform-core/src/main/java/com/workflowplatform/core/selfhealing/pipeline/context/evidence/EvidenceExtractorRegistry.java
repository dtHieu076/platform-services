package com.workflowplatform.core.selfhealing.pipeline.context.evidence;

import com.workflowplatform.core.selfhealing.domain.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class EvidenceExtractorRegistry {

    private final Map<EvidenceGroup, EvidenceExtractor> byGroup = new EnumMap<>(EvidenceGroup.class);

    public EvidenceExtractorRegistry(List<EvidenceExtractor> extractors) {
        for (EvidenceExtractor e : extractors) {
            if (byGroup.containsKey(e.supportedGroup())) {
                log.warn("duplicate_extractor_for_group group={}", e.supportedGroup());
            }
            byGroup.put(e.supportedGroup(), e);
        }
    }

    public List<Finding> runAll(FailureContext ctx) {
        return run(ctx, EnumSet.allOf(EvidenceGroup.class));
    }

    public List<Finding> run(FailureContext ctx, Set<EvidenceGroup> groups) {
        List<Finding> findings = new ArrayList<>();
        for (EvidenceGroup g : groups) {
            EvidenceExtractor e = byGroup.get(g);
            if (e == null)
                continue;
            try {
                List<Finding> partial = e.extract(ctx);
                if (partial != null && !partial.isEmpty())
                    findings.addAll(partial);
            } catch (RuntimeException ex) {
                log.warn("extractor_failed group={} error={}", g, ex.getMessage());
            }
        }
        return findings;
    }
}