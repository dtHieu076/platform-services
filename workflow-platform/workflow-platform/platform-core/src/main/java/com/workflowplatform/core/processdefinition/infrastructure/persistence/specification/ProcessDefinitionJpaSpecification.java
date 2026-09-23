package com.workflowplatform.core.processdefinition.infrastructure.persistence.specification;

import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessTagJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.TagMasterJpaEntity;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProcessDefinitionJpaSpecification {

    private ProcessDefinitionJpaSpecification() {
    }

    public static Specification<ProcessDefinitionJpaEntity> fromQuery(
            ListProcessDefinitionsQuery query
    ) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            /*
             * BR-030: Dữ liệu luôn bị cô lập theo environment.
             */
            predicates.add(
                    criteriaBuilder.equal(
                            root.get("environmentId"),
                            query.environmentId()
                    )
            );

            /*
             * Lọc trạng thái.
             */
            if (query.status() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("status")
                                ),
                                query.status().toLowerCase(Locale.ROOT)
                        )
                );
            }

            /*
             * Lọc theo team sở hữu được người dùng chọn.
             */
            if (query.ownerTeamId() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("ownerTeamId"),
                                query.ownerTeamId()
                        )
                );
            }

            /*
             * BR-002: Scoped RBAC.
             *
             * Platform Admin không bị giới hạn theo team.
             *
             * Người dùng không phải Platform Admin:
             * - Có scope: chỉ thấy quy trình thuộc các team trong scope.
             * - Không có scope: trả danh sách rỗng, không được bỏ điều kiện.
             */
            if (!query.platformAdmin()) {
                if (query.scopeTeamIds().isEmpty()) {
                    predicates.add(criteriaBuilder.disjunction());
                } else {
                    predicates.add(
                            root.get("ownerTeamId")
                                    .in(query.scopeTeamIds())
                    );
                }
            }

            /*
             * Tìm kiếm theo name hoặc bpmnProcessId.
             */
            if (query.search() != null) {
                String pattern = "%"
                        + query.search().toLowerCase(Locale.ROOT)
                        + "%";

                Predicate nameMatch = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")),
                        pattern
                );

                Predicate bpmnProcessIdMatch = criteriaBuilder.like(
                        criteriaBuilder.lower(
                                root.get("bpmnProcessId")
                        ),
                        pattern
                );

                predicates.add(
                        criteriaBuilder.or(
                                nameMatch,
                                bpmnProcessIdMatch
                        )
                );
            }

            /*
             * Lọc tags theo phép AND.
             *
             * Quy trình phải chứa đủ tất cả tag được yêu cầu.
             */
            if (!query.tags().isEmpty()) {
                Subquery<Long> tagCountSubquery
                        = criteriaQuery.subquery(Long.class);

                Root<ProcessTagJpaEntity> processTag
                        = tagCountSubquery.from(
                                ProcessTagJpaEntity.class
                        );

                Root<TagMasterJpaEntity> tagMaster
                        = tagCountSubquery.from(
                                TagMasterJpaEntity.class
                        );

                tagCountSubquery.select(
                        criteriaBuilder.countDistinct(
                                tagMaster.get("name")
                        )
                );

                tagCountSubquery.where(
                        criteriaBuilder.equal(
                                processTag.get("processDefinitionId"),
                                root.get("id")
                        ),
                        criteriaBuilder.equal(
                                processTag.get("tagMasterId"),
                                tagMaster.get("id")
                        ),
                        criteriaBuilder.lower(
                                tagMaster.get("name")
                        ).in(query.tags())
                );

                predicates.add(
                        criteriaBuilder.equal(
                                tagCountSubquery,
                                (long) query.tags().size()
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(Predicate[]::new)
            );
        };
    }
}
