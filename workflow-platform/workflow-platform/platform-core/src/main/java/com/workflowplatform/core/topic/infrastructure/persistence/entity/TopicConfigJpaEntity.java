package com.workflowplatform.core.topic.infrastructure.persistence.entity;

import com.workflowplatform.core.platform.persistence.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "topic_configs")
public class TopicConfigJpaEntity extends BaseEntity {
    @Column(name = "topic_id")
    private UUID topicId;

    @Column(name = "max_retry_count")
    private Integer maxRetryCount;

    @Column(name = "retry_backoff_millis")
    private Long retryBackoffMillis;

    @Column(name = "retry_timeout_millis")
    private Long retryTimeoutMillis;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "updated_by")
    private UUID updatedBy;
}
