package com.workflowplatform.core.processdefinition.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "tags_master")
@Getter
@Setter
@NoArgsConstructor
public class TagMasterEntity {

  @Id private UUID id;

  @Column(name = "name", nullable = false, unique = true, length = 64)
  private String name;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  public static TagMasterEntity create(String name) {
    Objects.requireNonNull(name, "name");
    TagMasterEntity entity = new TagMasterEntity();
    entity.setId(UUID.randomUUID());
    entity.setName(name);
    return entity;
  }
}
