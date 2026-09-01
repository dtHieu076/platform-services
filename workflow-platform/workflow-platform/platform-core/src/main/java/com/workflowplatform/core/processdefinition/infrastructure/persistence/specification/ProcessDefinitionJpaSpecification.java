package com.workflowplatform.core.processdefinition.infrastructure.persistence.specification;

import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Xây dựng truy vấn động JPA Criteria hỗ trợ tìm kiếm, lọc trạng thái, lọc team
 * và giới hạn Scoped RBAC (BR-002).
 */
public final class ProcessDefinitionJpaSpecification {

    private ProcessDefinitionJpaSpecification() {
    }

    public static Specification<ProcessDefinitionJpaEntity> fromQuery(ListProcessDefinitionsQuery query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Luôn cô lập theo môi trường (BR-030)
            predicates.add(criteriaBuilder.equal(root.get("environmentId"), query.environmentId()));

            // 2. Lọc theo trạng thái nếu có
            if (query.status() != null && !query.status().isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("status")),
                        query.status().toLowerCase(Locale.ROOT)));
            }

            // 3. Lọc theo team sở hữu chỉ định
            if (query.ownerTeamId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("ownerTeamId"), query.ownerTeamId()));
            }

            // 4. Giới hạn hiển thị theo phạm vi Scoped RBAC (BR-002) đối với
            // non-Platform-Admin
            if (query.scopeTeamIds() != null && !query.scopeTeamIds().isEmpty()) {
                predicates.add(root.get("ownerTeamId").in(query.scopeTeamIds()));
            }

            // 5. Tìm kiếm theo tên quy trình hoặc BPMN Process ID
            if (query.search() != null && !query.search().isBlank()) {
                String pattern = "%" + query.search().toLowerCase(Locale.ROOT) + "%";
                Predicate nameMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern);
                Predicate keyMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("bpmnProcessId")), pattern);
                predicates.add(criteriaBuilder.or(nameMatch, keyMatch));
            }

            // Sắp xếp mặc định theo thời gian tạo mới nhất
            criteriaQuery.orderBy(criteriaBuilder.desc(root.get("createdAt")));

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
