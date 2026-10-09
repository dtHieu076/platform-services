package com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessTagRepositoryPort;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.*;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.*;
import java.time.Clock;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaProcessTagRepositoryAdapter implements ProcessTagRepositoryPort {
  private final ProcessTagSpringDataRepository processTags;
  private final TagMasterSpringDataRepository tagMasters;
  private final Clock clock;

  public List<String> findTagNames(UUID processDefinitionId) {
    return processTags.findByProcessDefinitionId(processDefinitionId).stream()
        .map(
            t ->
                tagMasters
                    .findById(t.getTagMasterId())
                    .map(TagMasterJpaEntity::getName)
                    .orElse(null))
        .filter(Objects::nonNull)
        .toList();
  }

  public void replaceTags(UUID processDefinitionId, List<String> tagNames) {
    processTags.deleteByProcessDefinitionId(processDefinitionId);
    if (tagNames == null) return;
    for (String name : tagNames) {
      TagMasterJpaEntity master =
          tagMasters
              .findByName(name)
              .orElseGet(
                  () -> {
                    var e = new TagMasterJpaEntity();
                    e.setId(UUID.randomUUID());
                    e.setName(name);
                    e.setCreatedAt(clock.instant());
                    return tagMasters.save(e);
                  });
      var link = new ProcessTagJpaEntity();
      link.setId(UUID.randomUUID());
      link.setProcessDefinitionId(processDefinitionId);
      link.setTagMasterId(master.getId());
      link.setCreatedAt(clock.instant());
      processTags.save(link);
    }
  }
}
