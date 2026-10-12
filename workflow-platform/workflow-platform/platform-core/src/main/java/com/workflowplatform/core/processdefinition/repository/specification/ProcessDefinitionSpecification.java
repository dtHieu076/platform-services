package com.workflowplatform.core.processdefinition.repository.specification;

import com.workflowplatform.core.processdefinition.dto.request.ListProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTagEntity;
import com.workflowplatform.core.processdefinition.entity.TagMasterEntity;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ProcessDefinitionSpecification {

  private ProcessDefinitionSpecification() {}

  public static Specification<ProcessDefinitionEntity> fromRequest(
      UUID environmentId, ListProcessDefinitionsRequest request, ActorPrincipal actor) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      List<Predicate> predicates = new ArrayList<>();

      // 1. Environment isolation (BR-030)
      predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));

      // 2. Filter theo status
      if (request.status() != null && !request.status().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("status")),
                request.status().toLowerCase(Locale.ROOT)));
      }

      // 3. Filter theo owner team (nếu user chủ động chọn)
      if (request.ownerTeamId() != null) {
        predicates.add(criteriaBuilder.equal(root.get("ownerTeamId"), request.ownerTeamId()));
      }

      // 4. Scoped RBAC (BR-002)
      //    - platformAdmin: bỏ qua filter scope
      //    - user có scope: chỉ thấy process thuộc team trong scope
      //    - user không có scope: trả list rỗng (disjunction = luôn false)
      if (!actor.isPlatformAdmin()) {
        if (actor.teamScopeIds().isEmpty()) {
          predicates.add(criteriaBuilder.disjunction());
        } else {
          predicates.add(root.get("ownerTeamId").in(actor.teamScopeIds()));
        }
      }

      // 5. Search theo name hoặc bpmnProcessId
      if (request.search() != null && !request.search().isBlank()) {
        String pattern = "%" + request.search().toLowerCase(Locale.ROOT) + "%";

        Predicate nameMatch =
            criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern);
        Predicate bpmnProcessIdMatch =
            criteriaBuilder.like(criteriaBuilder.lower(root.get("bpmnProcessId")), pattern);

        predicates.add(criteriaBuilder.or(nameMatch, bpmnProcessIdMatch));
      }

      // 6. Filter tags theo phép AND — process phải chứa đủ tất cả tag
      if (request.tags() != null && !request.tags().isEmpty()) {
        Subquery<Long> tagCountSubquery = criteriaQuery.subquery(Long.class);
        Root<ProcessTagEntity> processTag = tagCountSubquery.from(ProcessTagEntity.class);
        Root<TagMasterEntity> tagMaster = tagCountSubquery.from(TagMasterEntity.class);

        tagCountSubquery.select(criteriaBuilder.countDistinct(tagMaster.get("name")));

        tagCountSubquery.where(
            criteriaBuilder.equal(processTag.get("processDefinitionId"), root.get("id")),
            criteriaBuilder.equal(processTag.get("tagMasterId"), tagMaster.get("id")),
            criteriaBuilder.lower(tagMaster.get("name")).in(request.tags()));

        predicates.add(criteriaBuilder.equal(tagCountSubquery, (long) request.tags().size()));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
