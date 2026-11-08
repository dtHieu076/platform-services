package com.workflowplatform.core.systemconfig.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "environments")
@Getter
@Setter
@NoArgsConstructor
public class EnvironmentEntity {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-z][a-z0-9-]{1,99}$");

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_production", nullable = false)
    private boolean production;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static EnvironmentEntity create(
            String name, String displayName, String description, boolean production) {

        String normalizedName = validateAndNormalizeName(name);

        Objects.requireNonNull(displayName, "displayName");
        String normalizedDisplayName = displayName.trim();
        if (normalizedDisplayName.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Display name is required");
        }

        EnvironmentEntity entity = new EnvironmentEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(normalizedName);
        entity.setDisplayName(normalizedDisplayName);
        entity.setDescription(description == null || description.isBlank() ? null : description.trim());
        entity.setProduction(production);
        return entity;
    }

    // ============================================================
    // private
    // ============================================================

    private static String validateAndNormalizeName(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Environment name is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!NAME_PATTERN.matcher(normalized).matches()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Invalid environment name");
        }
        return normalized;
    }
}
