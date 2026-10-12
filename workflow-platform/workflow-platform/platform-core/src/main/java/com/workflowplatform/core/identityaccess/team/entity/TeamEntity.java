package com.workflowplatform.core.identityaccess.team.entity;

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
@Table(name = "teams")
@Getter
@Setter
@NoArgsConstructor
public class TeamEntity {

  private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9_-]{1,64}$");
  private static final int DISPLAY_NAME_MIN = 2;
  private static final int DISPLAY_NAME_MAX = 120;
  private static final int DESCRIPTION_MAX = 500;

  @Id private UUID id;

  @Column(name = "name", nullable = false, unique = true, length = 100)
  private String name;

  @Column(name = "display_name", nullable = false, length = 255)
  private String displayName;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static TeamEntity createNew(
      String name, String displayName, String description, Instant now) {

    Objects.requireNonNull(now, "now must not be null");

    TeamEntity entity = new TeamEntity();
    entity.setId(UUID.randomUUID());
    entity.setName(validateAndNormalizeSlug(name));
    entity.setDisplayName(validateAndNormalizeDisplayName(displayName));
    entity.setDescription(normalizeDescription(description));
    entity.setDeletedAt(null);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  /** Cập nhật displayName + description. Slug bất biến (BR-UR09-04). */
  public void update(String nextDisplayName, String nextDescription) {
    assertNotDeleted();
    this.displayName = validateAndNormalizeDisplayName(nextDisplayName);
    this.description = normalizeDescription(nextDescription);
    // `name` (slug) — bất biến
  }

  /** Soft-delete team. Idempotent — gọi 2 lần không throw. */
  public void delete(Instant now) {
    if (this.deletedAt != null) {
      return;
    }
    Objects.requireNonNull(now, "now must not be null");
    this.deletedAt = now;
  }

  // ============================================================
  // QUERY HELPERS
  // ============================================================

  public boolean isDeleted() {
    return this.deletedAt != null;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private void assertNotDeleted() {
    if (isDeleted()) {
      throw BusinessException.of(
          ErrorCode.TEAM_ALREADY_DELETED, "Team đã bị xóa mềm và không thể thao tác");
    }
  }

  private static String validateAndNormalizeSlug(String value) {
    Objects.requireNonNull(value, "teamName must not be null");
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!SLUG_PATTERN.matcher(normalized).matches()) {
      throw BusinessException.of(
          ErrorCode.INVALID_TEAM_SLUG,
          "Mã định danh Team (slug) không hợp lệ. Phải có độ dài từ 1 đến 64 ký tự "
              + "và chỉ chứa chữ thường, số, dấu gạch nối hoặc gạch dưới.");
    }
    return normalized;
  }

  private static String validateAndNormalizeDisplayName(String value) {
    Objects.requireNonNull(value, "displayName must not be null");
    String normalized = value.replaceAll("\\s+", " ").trim();
    if (normalized.length() < DISPLAY_NAME_MIN || normalized.length() > DISPLAY_NAME_MAX) {
      throw BusinessException.of(
          ErrorCode.INVALID_TEAM_NAME,
          "Tên hiển thị Team phải từ " + DISPLAY_NAME_MIN + " đến " + DISPLAY_NAME_MAX + " ký tự");
    }
    return normalized;
  }

  private static String normalizeDescription(String value) {
    if (value == null) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.length() > DESCRIPTION_MAX) {
      throw BusinessException.of(
          ErrorCode.INVALID_TEAM_DESCRIPTION,
          "Mô tả Team không được vượt quá " + DESCRIPTION_MAX + " ký tự");
    }
    return normalized.isEmpty() ? null : normalized;
  }
}
