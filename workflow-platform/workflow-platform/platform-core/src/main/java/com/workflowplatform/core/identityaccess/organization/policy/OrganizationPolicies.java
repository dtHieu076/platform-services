package com.workflowplatform.core.identityaccess.organization.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

public final class OrganizationPolicies {
  private OrganizationPolicies() {}

  @Component
  public static class SlugPolicy {

    private static final int MAX_SLUG_LENGTH = 64;
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_HYPHENS = Pattern.compile("^-+|-+$");

    public String slugify(String input) {
      if (input == null || input.isBlank()) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SLUG_SOURCE_EMPTY");
      }
      String ascii =
          COMBINING_MARKS
              .matcher(Normalizer.normalize(input.trim(), Normalizer.Form.NFD))
              .replaceAll("")
              .replace('đ', 'd')
              .replace('Đ', 'D');
      String slug =
          NON_ALPHANUMERIC.matcher(ascii.toLowerCase(Locale.ROOT)).replaceAll("-");
      slug = EDGE_HYPHENS.matcher(slug).replaceAll("");
      if (slug.isBlank()) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SLUG_GENERATION_EMPTY");
      }
      return slug.length() > MAX_SLUG_LENGTH ? slug.substring(0, MAX_SLUG_LENGTH) : slug;
    }
  }

  @Component
  public static class CreationPolicy {

    public void validateUniqueSlug(boolean slugExists) {
      if (slugExists) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_SLUG_ALREADY_EXISTS");
      }
    }
  }

  @Component
  public static class MemberRolePolicy {

    public void validateOwnerChange(long otherActiveOwners) {
      if (otherActiveOwners <= 0) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_LAST_OWNER_PROTECTION");
      }
    }

    public void validateSelfDemotion(boolean isSelfDemotion) {
      if (isSelfDemotion) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_CANNOT_DEMOTE_SELF");
      }
    }

    public void validateSelfRemoval(boolean isSelfRemoval) {
      if (isSelfRemoval) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_CANNOT_REMOVE_SELF");
      }
    }
  }

  @Component
  public static class InvitationPolicy {

    public void validateNotAlreadyMember(boolean alreadyMember) {
      if (alreadyMember) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_MEMBER_ALREADY_EXISTS");
      }
    }

    public void validateNotPending(boolean pendingExists) {
      if (pendingExists) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "ORGANIZATION_INVITATION_ALREADY_PENDING");
      }
    }
  }
}