package com.workflow_platform.core.common.base;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@MappedSuperclass
public abstract class BaseEntity {
    @Id
    private UUID id;
    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;
}
