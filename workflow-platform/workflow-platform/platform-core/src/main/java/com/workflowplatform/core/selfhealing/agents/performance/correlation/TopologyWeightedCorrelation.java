package com.workflowplatform.core.selfhealing.agents.performance.correlation;

import com.workflowplatform.core.selfhealing.agents.performance.source.ChangeEventReader;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component("topologyWeightedCorrelation")
@RequiredArgsConstructor
public class TopologyWeightedCorrelation implements CorrelationStrategy {

  private static final Duration CORRELATION_WINDOW = Duration.ofMinutes(60);

  private final TopologyResolverPort topologyResolver;

  @Override
  public List<CorrelatedChange> correlate(
      String elementId,
      String processKey,
      Instant changePoint,
      List<ChangeEventReader.ChangeEventView> candidates) {
    TopologyContext topology = topologyResolver.resolve(elementId, processKey);
    return candidates.stream()
        .map(change -> toCorrelatedChange(topology, change, changePoint))
        .filter(c -> c.correlationScore() > 0.0)
        .toList();
  }

  private CorrelatedChange toCorrelatedChange(
      TopologyContext topology, ChangeEventReader.ChangeEventView change, Instant changePoint) {
    long deltaMin = Math.abs(Duration.between(change.occurredAt(), changePoint).toMinutes());
    double timeScore = Math.max(0.0, 1.0 - (double) deltaMin / CORRELATION_WINDOW.toMinutes());
    double topologyWeight = computeTopologyWeight(topology, change);
    double score = timeScore * topologyWeight;
    return new CorrelatedChange(
        change.id(), change.changeType(), score, deltaMin, change.occurredAt());
  }

  private double computeTopologyWeight(
      TopologyContext topology, ChangeEventReader.ChangeEventView change) {
    if (change.processDefinitionId() != null
        && change.processDefinitionId().equals(topology.processDefinitionId())) {
      return 1.0;
    }
    if (change.topicId() != null && topology.servingTopicIds().contains(change.topicId())) {
      return "TOPIC_CONFIG_CHANGED".equals(change.changeType()) ? 0.9 : 0.7;
    }
    if (change.workerId() != null && topology.servingWorkers().contains(change.workerId())) {
      return "WORKER_VERSION_CHANGED".equals(change.changeType()) ? 0.85 : 0.6;
    }
    return 0.0;
  }

  public interface TopologyResolverPort {
    TopologyContext resolve(String elementId, String processKey);
  }

  public record TopologyContext(
      UUID processDefinitionId, Set<String> servingTopicIds, Set<String> servingWorkers) {}
}
