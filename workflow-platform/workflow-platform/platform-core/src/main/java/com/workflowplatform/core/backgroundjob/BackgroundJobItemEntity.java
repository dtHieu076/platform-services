package com.workflowplatform.core.backgroundjob;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "background_job_items")
public class BackgroundJobItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "background_job_id", nullable = false)
    private UUID backgroundJobId;

    @Column(name = "item_key", nullable = false, length = 255)
    private String itemKey;

    @Column(name = "status", nullable = false, length = 50)
    private String status; // success | failed | skipped

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();
}