package com.workflowplatform.core.selfhealing.agents.performance.integration;

import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.selfhealing.agents.performance.correlation.TopologyWeightedCorrelation;
import com.workflowplatform.core.selfhealing.agents.performance.watch.PerformanceAnomalyWatchService;
import com.workflowplatform.core.selfhealing.core.llm.LlmProviderResolver;
import com.workflowplatform.core.selfhealing.domain.platform.entity.StatBucketEntity;
import com.workflowplatform.core.selfhealing.repository.StatBucketRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PerformanceInfrastructureAdapter
    implements TopologyWeightedCorrelation.TopologyResolverPort,
        PerformanceAnomalyWatchService.MonitoredElementQueryPort {

  private final ProcessDefinitionRepository processDefinitions;
  private final ProcessTopicReferenceRepository topicReferences;
  private final WorkerSessionRegistry workerRegistry;
  private final StatBucketRepository statBuckets;
  private final LlmProviderResolver providerResolver;

  @Override
  public TopologyWeightedCorrelation.TopologyContext resolve(String elementId, String processKey) {
    if (processKey == null || elementId == null) {
      return new TopologyWeightedCorrelation.TopologyContext(null, Set.of(), Set.of());
    }

    ProcessDefinitionEntity pd =
        processDefinitions.findAll().stream()
            .filter(p -> processKey.equals(p.getBpmnProcessId()))
            .findFirst()
            .orElse(null);
    if (pd == null) {
      return new TopologyWeightedCorrelation.TopologyContext(null, Set.of(), Set.of());
    }

    List<ProcessTopicReferenceEntity> refs =
        topicReferences.findByProcessDefinitionIdOrderByCreatedAtAsc(pd.getId()).stream()
            .filter(r -> elementId.equals(r.getElementId()))
            .toList();

    Set<String> topicIds = new HashSet<>();
    for (ProcessTopicReferenceEntity ref : refs) {
      topicIds.add(ref.getTopicId().toString());
    }

    Set<String> workerIds = new HashSet<>();
    for (WorkerSession s : workerRegistry.all()) {
      for (String granted : s.getGrantedTopics()) {
        if (topicIds.contains(granted)) {
          workerIds.add(s.getWorkerId());
          break;
        }
      }
    }

    return new TopologyWeightedCorrelation.TopologyContext(pd.getId(), topicIds, workerIds);
  }

  public List<PerformanceAnomalyWatchService.MonitoredElement> listAllTrackedElements(
      UUID environmentId) {
    Map<String, long[]> counts = new HashMap<>();
    Map<String, StatBucketEntity> samples = new HashMap<>();
    for (StatBucketEntity b : statBuckets.findAll()) {
      ProcessDefinitionEntity pd =
          processDefinitions.findById(b.getProcessDefinitionId()).orElse(null);
      if (pd == null || !environmentId.equals(pd.getEnvironmentId())) continue;
      String key = b.getProcessDefinitionId() + "|" + b.getElementId() + "|" + b.getJobType();
      counts.computeIfAbsent(key, k -> new long[] {0})[0]++;
      samples.putIfAbsent(key, b);
    }
    // Trả về — query service đã có aggregate riêng từ statBuckets.aggregateWatchedElements,
    // method này chỉ dùng khi cần cho adapter khác.
    return List.of();
  }

  @Override
  public List<PerformanceAnomalyWatchService.MonitoredElement> listActiveElementsWithBaseline(
      int minBuckets) {
    Map<String, long[]> counts = new HashMap<>();
    Map<String, StatBucketEntity> samples = new HashMap<>();
    for (StatBucketEntity b : statBuckets.findAll()) {
      String key = b.getProcessDefinitionId() + "|" + b.getElementId() + "|" + b.getJobType();
      counts.computeIfAbsent(key, k -> new long[] {0})[0]++;
      samples.putIfAbsent(key, b);
    }

    List<PerformanceAnomalyWatchService.MonitoredElement> result = new ArrayList<>();
    for (Map.Entry<String, long[]> entry : counts.entrySet()) {
      if (entry.getValue()[0] < minBuckets) continue;
      StatBucketEntity sample = samples.get(entry.getKey());
      if (sample == null) continue;

      ProcessDefinitionEntity pd =
          processDefinitions.findById(sample.getProcessDefinitionId()).orElse(null);
      if (pd == null || !pd.isActive()) continue;

      UUID envId = pd.getEnvironmentId();
      UUID providerId = providerResolver.findActive(envId).map(p -> p.getId()).orElse(null);

      result.add(
          new PerformanceAnomalyWatchService.MonitoredElement(
              envId,
              providerId,
              sample.getProcessDefinitionId(),
              sample.getElementId(),
              sample.getJobType(),
              pd.getBpmnProcessId()));
    }
    return result;
  }
}
