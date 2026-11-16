package com.workflowplatform.core.identityaccess.organization;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.CreateOrganizationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.InviteMemberRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationDetailResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationMemberResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationSummaryResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.TransferOwnershipRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.UpdateMemberRoleRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.UpdateOrganizationRequest;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationCommandService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationInvitationService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationMemberCommandService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationQueryService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationController {

  private final OrganizationCommandService commandService;
  private final OrganizationQueryService queryService;
  private final OrganizationInvitationService invitationService;
  private final OrganizationMemberCommandService memberCommandService;
  private final ActorContextPort actorContext;

  @GetMapping
  public ResponseEntity<ApiResponse<List<OrganizationSummaryResponse>>> list() {
    return ResponseEntity.ok(ApiResponse.success(queryService.listForUser(currentUserId())));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<OrganizationResponse>> create(
      @Valid @RequestBody CreateOrganizationRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(commandService.create(currentUserId(), request)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<OrganizationDetailResponse>> detail(@PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(queryService.detail(currentUserId(), id)));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<OrganizationResponse>> update(
      @PathVariable UUID id, @RequestBody UpdateOrganizationRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(commandService.update(currentUserId(), id, request)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    commandService.delete(currentUserId(), id);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/{id}/default")
  public ResponseEntity<Void> setDefault(@PathVariable UUID id) {
    commandService.setDefault(currentUserId(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/leave")
  public ResponseEntity<Void> leave(@PathVariable UUID id) {
    memberCommandService.leave(currentUserId(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/transfer-ownership")
  public ResponseEntity<Void> transferOwnership(
      @PathVariable UUID id, @Valid @RequestBody TransferOwnershipRequest request) {
    memberCommandService.transferOwnership(currentUserId(), id, request.newOwnerUserId());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/members")
  public ResponseEntity<ApiResponse<List<OrganizationMemberResponse>>> members(
      @PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(queryService.listMembers(currentUserId(), id)));
  }

  @PutMapping("/{id}/members/{userId}/role")
  public ResponseEntity<Void> changeRole(
      @PathVariable UUID id,
      @PathVariable UUID userId,
      @RequestBody UpdateMemberRoleRequest request) {
    memberCommandService.changeRole(currentUserId(), id, userId, request.role());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{id}/members/{userId}")
  public ResponseEntity<Void> removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
    memberCommandService.remove(currentUserId(), id, userId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/invitations")
  public ResponseEntity<ApiResponse<List<InvitationResponse>>> listInvitations(
      @PathVariable UUID id) {
    return ResponseEntity.ok(
        ApiResponse.success(invitationService.listPending(currentUserId(), id)));
  }

  @PostMapping("/{id}/invitations")
  public ResponseEntity<ApiResponse<InvitationResponse>> invite(
      @PathVariable UUID id, @Valid @RequestBody InviteMemberRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(invitationService.invite(currentUserId(), id, request)));
  }

  @PostMapping("/{id}/invitations/{invitationId}/resend")
  public ResponseEntity<Void> resendInvitation(
      @PathVariable UUID id, @PathVariable UUID invitationId) {
    invitationService.resend(currentUserId(), id, invitationId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{id}/invitations/{invitationId}")
  public ResponseEntity<Void> revokeInvitation(
      @PathVariable UUID id, @PathVariable UUID invitationId) {
    invitationService.revoke(currentUserId(), id, invitationId);
    return ResponseEntity.noContent().build();
  }

  private UUID currentUserId() {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    if (!actor.isUser()) {
      throw new IllegalStateException("USER_ACTOR_REQUIRED");
    }
    return actor.id();
  }
}
