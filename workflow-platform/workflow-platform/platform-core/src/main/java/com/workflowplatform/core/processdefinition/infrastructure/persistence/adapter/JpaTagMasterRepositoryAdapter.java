package com.workflowplatform.core.processdefinition.infrastructure.persistence.adapter;

import com.workflowplatform.core.processdefinition.application.port.out.TagMasterRepositoryPort;
import com.workflowplatform.core.processdefinition.application.view.TagMasterView;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.TagMasterJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.TagMasterSpringDataRepository;
import java.time.Clock;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaTagMasterRepositoryAdapter implements TagMasterRepositoryPort {
  private final TagMasterSpringDataRepository repo;
  private final Clock clock;

  public List<TagMasterView> list(String search, int limit) {
    return repo.findAll(PageRequest.of(0, Math.max(1, Math.min(limit, 50)))).stream()
        .map(e -> new TagMasterView(e.getId(), e.getName()))
        .toList();
  }

  public void ensureTagsExist(List<String> tagNames) {
    if (tagNames == null) return;
    tagNames.forEach(
        name ->
            repo.findByName(name)
                .orElseGet(
                    () -> {
                      var e = new TagMasterJpaEntity();
                      e.setId(UUID.randomUUID());
                      e.setName(name);
                      e.setCreatedAt(clock.instant());
                      return repo.save(e);
                    }));
  }
}
