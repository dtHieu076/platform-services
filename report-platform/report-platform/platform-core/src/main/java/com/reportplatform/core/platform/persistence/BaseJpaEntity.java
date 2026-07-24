package com.reportplatform.core.platform.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class kỹ thuật cho mọi JpaEntity trong tầng infrastructure.
 * KHÔNG dùng ở tầng domain — domain có Aggregate riêng.
 *
 * <p>Ràng buộc §6 R7: chỉ nằm trong ..infrastructure.persistence.entity..
 * hoặc class base ở platform.persistence.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class BaseJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
