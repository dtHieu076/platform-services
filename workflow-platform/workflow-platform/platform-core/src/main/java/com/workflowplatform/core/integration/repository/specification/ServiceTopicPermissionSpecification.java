package com.workflowplatform.core.integration.repository.specification;

import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Specification filter cho {@link ServiceTopicPermissionEntity}.
 *
 * <p>Reserved cho endpoint list phẳng (chưa dùng trong phase 1) — đã chuẩn bị để tránh migration
 * schema khi mở rộng.
 */
public final class ServiceTopicPermissionSpecification {

  private ServiceTopicPermissionSpecification() {}

  public static Specification<ServiceTopicPermissionEntity> fromFilter(
      UUID serviceId, String search, Boolean revoked) {

    return (root, cq, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.equal(root.get("serviceId"), serviceId));

      if (revoked != null) {
        if (revoked) {
          predicates.add(cb.isNotNull(root.get("revokedAt")));
        } else {
          predicates.add(cb.isNull(root.get("revokedAt")));
        }
      }

      if (search != null && !search.isBlank()) {
        String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
        predicates.add(cb.like(cb.lower(root.get("topicName")), pattern));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
