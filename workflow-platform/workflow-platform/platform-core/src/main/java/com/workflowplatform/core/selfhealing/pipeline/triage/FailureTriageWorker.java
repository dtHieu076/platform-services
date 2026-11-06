package com.workflowplatform.core.selfhealing.pipeline.triage;

import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.pipeline.agent.model.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.pipeline.agent.prompt.AgentPromptBuilder;
import com.workflowplatform.core.selfhealing.pipeline.agent.session.AgentSessionManager;
import com.workflowplatform.core.selfhealing.pipeline.context.FindingAnalyzer;
import com.workflowplatform.core.selfhealing.pipeline.triage.catalog.CatalogMatchResult;
import com.workflowplatform.core.selfhealing.pipeline.triage.catalog.CatalogMatchService;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.service.FailureLifecycleService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Router: quyết định fast-path playbook hay agent.
 * Playbook chưa có executor riêng trong phiên bản này nên KHÔNG tạo session
 * mode=PLAYBOOK với provider null (sẽ chết AUTH). Thay vào đó ghi nhận và
 * để agent xử lý như ca thường — không tạo đường thực thi thứ hai.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FailureTriageWorker {

    private final FailureRepository failures;
    private final CatalogMatchService catalog;
    private final FailureLifecycleService lifecycle;
    private final AgentSessionManager sessions;
    private final AgentPromptBuilder prompts;
    private final FindingAnalyzer analyzer;
    private final SelfHealingEnvironmentConfigService envConfig;
    private final LlmProviderResolver resolver;

    @Value("${platform.selfhealing.triage.batch-size:50}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${platform.selfhealing.triage.poll-interval-ms:30000}")
    public void runOnce() {
        List<FailureEntity> detected = failures.findDetectedOfEnabledEnvs(
                PageRequest.of(0, batchSize));
        if (detected.isEmpty())
            return;

        int playbookMatched = 0, agent = 0, degraded = 0;
        for (FailureEntity f : detected) {
            try {
                var cfg = envConfig.getOrCreate(f.getEnvironmentId());
                Optional<CatalogMatchResult> match = catalog.match(f);
                if (match.isPresent() && hasPlaybook(match.get())) {
                    playbookMatched++;
                    log.info("triage_playbook_match failureId={} code={} (agent path used until playbook runner ships)",
                            f.getId(), match.get().entry().getCode());
                }

                boolean aiAvailable = cfg.isAiEnabled()
                        && resolver.findActive(f.getEnvironmentId()).isPresent();
                if (aiAvailable) {
                    var provider = resolver.findActive(f.getEnvironmentId()).orElseThrow();
                    sessions.create(f, "AGENT", "AUTO",
                            AutonomyLevel.valueOf("L" + cfg.getAutonomyLevel()),
                            provider.getId(), provider.getProvider(), provider.getModel(),
                            prompts.buildBriefing(f));
                    agent++;
                } else {
                    try {
                        analyzer.analyze(f, Set.of(EvidenceGroup.values()));
                    } catch (RuntimeException ex) {
                        log.debug("degraded_analyze_failed {}", ex.getMessage());
                    }
                    lifecycle.transition(f.getId(), FailureStatus.ESCALATED,
                            "degraded: no AI available", null);
                    degraded++;
                }
            } catch (RuntimeException ex) {
                log.warn("triage_route_failed failureId={} error={}", f.getId(), ex.getMessage());
            }
        }
        log.info("triage_router total={} playbookMatched={} agent={} degraded={}",
                detected.size(), playbookMatched, agent, degraded);
    }

    private static boolean hasPlaybook(CatalogMatchResult m) {
        ErrorCatalogEntryEntity e = m.entry();
        return e.getPlaybookJson() != null && !e.getPlaybookJson().isEmpty();
    }
}