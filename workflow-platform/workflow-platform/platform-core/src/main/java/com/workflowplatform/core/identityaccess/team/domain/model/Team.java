package com.workflowplatform.core.identityaccess.team.domain.model;

import com.workflowplatform.core.identityaccess.team.domain.valueobject.*;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain Aggregate Root đại diện cho Team trong hệ thống.
 * Thiết kế theo nguyên lý Bất biến (Immutable Domain Model - Copy on Write).
 */
public final class Team {

    private final TeamId id;
    private final TeamName name;
    private final TeamDisplayName displayName;
    private final TeamDescription description;
    private final Instant deletedAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Team(
            TeamId id,
            TeamName name,
            TeamDisplayName displayName,
            TeamDescription description,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName must not be null");
        this.description = description == null ? TeamDescription.of(null) : description;
        this.deletedAt = deletedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static Team createNew(String name, String displayName, String description, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Team(
                TeamId.generate(),
                TeamName.of(name),
                TeamDisplayName.of(displayName),
                TeamDescription.of(description),
                null,
                now,
                now
        );
    }

    public static Team reconstitute(
            UUID id,
            String name,
            String displayName,
            String description,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        return new Team(
                TeamId.of(id),
                TeamName.of(name),
                TeamDisplayName.of(displayName),
                TeamDescription.of(description),
                deletedAt,
                createdAt,
                updatedAt
        );
    }

    public Team update(String nextDisplayName, String nextDescription, Instant now) {
        assertNotDeleted();
        Objects.requireNonNull(now, "now must not be null");
        return new Team(
                id,
                name, // Slug bất biến (BR-UR09-04)
                TeamDisplayName.of(nextDisplayName),
                TeamDescription.of(nextDescription),
                deletedAt,
                createdAt,
                now
        );
    }

    public Team delete(Instant now) {
        if (deletedAt != null) {
            return this;
        }
        Objects.requireNonNull(now, "now must not be null");
        return new Team(
                id,
                name,
                displayName,
                description,
                now,
                createdAt,
                now
        );
    }

    private void assertNotDeleted() {
        if (deletedAt != null) {
            throw new BusinessException(
                    ErrorCode.TEAM_ALREADY_DELETED,
                    "Team đã bị xóa mềm và không còn hiệu lực để thực hiện thao tác."
            );
        }
    }

    public boolean deleted() {
        return deletedAt != null;
    }

    public TeamId id() {
        return id;
    }

    public TeamName name() {
        return name;
    }

    public TeamDisplayName displayName() {
        return displayName;
    }

    public TeamDescription description() {
        return description;
    }

    public Instant deletedAt() {
        return deletedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
