package com.workflowplatform.core.selfhealing.agents.performance.correlation;

import com.workflowplatform.core.selfhealing.agents.performance.source.ChangeEventReader;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component("flatCorrelation")
@Profile("evaluation")
public class FlatCorrelation implements CorrelationStrategy {

  private static final Duration CORRELATION_WINDOW = Duration.ofMinutes(60);

  @Override
  public List<CorrelatedChange> correlate(
      String elementId,
      String processKey,
      Instant changePoint,
      List<ChangeEventReader.ChangeEventView> candidates) {
    return candidates.stream()
        .map(change -> {
          long deltaMin = Math.abs(Duration.between(change.occurredAt(), changePoint).toMinutes());
          double score = Math.max(0.0, 1.0 - (double) deltaMin / CORRELATION_WINDOW.toMinutes());
          return new CorrelatedChange(
              change.id(), change.changeType(), score, deltaMin, change.occurredAt());
        })
        .toList();
  }
}
