package com.workflowplatform.core.topic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * UC-30, UC-31. retry_backoff_strategy is computed entirely at Platform level, then
 * passed as retryBackOff (Duration) to FailJobCommand (native Zeebe >= 8.1).
 */
@Getter
@Setter
@Entity
@Table(name = "topic_configs")
public class TopicConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "topic_id", nullable = false, unique = true)
    private UUID topicId;

    @Column(name = "lock_timeout_ms", nullable = false)
    private int lockTimeoutMs = 300000;

    @Column(name = "retry_max_count", nullable = false)
    private int retryMaxCount = 3;

    @Column(name = "retry_backoff_strategy", nullable = false, length = 50)
    private String retryBackoffStrategy = "fixed"; // fixed / exponential

    @Column(name = "retry_initial_interval_ms", nullable = false)
    private int retryInitialIntervalMs = 5000;

    @Column(name = "retry_backoff_multiplier", precision = 4, scale = 2)
    private BigDecimal retryBackoffMultiplier = BigDecimal.valueOf(2.0);

    @Column(name = "retry_max_interval_ms")
    private Integer retryMaxIntervalMs;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
