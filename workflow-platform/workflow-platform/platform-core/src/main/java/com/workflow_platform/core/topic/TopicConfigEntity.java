package com.workflow_platform.core.topic;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "topic_configs")
public class TopicConfigEntity extends BaseEntity {
    private UUID topicId;
    private int lockTimeoutMs;
    private int retryMaxCount;
    private String retryBackoffStrategy;
    private int retryInitialIntervalMs;
    private BigDecimal retryBackoffMultiplier;
    private Integer retryMaxIntervalMs;
    private UUID updatedBy;
}
