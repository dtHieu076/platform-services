package com.workflowplatform.core.identityaccess.user;

import com.workflowplatform.core.identityaccess.user.dto.request.CreateUserRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ListUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.LookupUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserRolesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ReplaceUserTeamScopesRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.UpdateUserProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.UserActivityHistoryResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserLookupResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserPageResponse;
import com.workflowplatform.core.identityaccess.user.service.UserCommandService;
import com.workflowplatform.core.identityaccess.user.service.UserQueryService;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

  private final UserCommandService commandService;
  private final UserQueryService queryService;

  @PostMapping
  public ResponseEntity<ApiResponse<UserDetailResponse>> create(
      @Valid @RequestBody CreateUserRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(commandService.create(request)));
  }

  @GetMapping
  public ResponseEntity<ApiResponse<UserPageResponse>> list(
      @ModelAttribute ListUsersRequest request) {
    return ResponseEntity.ok(ApiResponse.success(queryService.list(request)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<UserDetailResponse>> get(@PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(queryService.getById(id)));
  }

  @GetMapping("/lookup")
  public ResponseEntity<ApiResponse<List<UserLookupResponse>>> lookup(
      @RequestParam(required = false) String search, @RequestParam(defaultValue = "20") int limit) {
    return ResponseEntity.ok(
        ApiResponse.success(queryService.lookup(new LookupUsersRequest(search, limit))));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<UserDetailResponse>> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateUserProfileRequest request) {
    return ResponseEntity.ok(ApiResponse.success(commandService.updateProfile(id, request)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> disable(
      @PathVariable UUID id, @RequestParam(required = false) String reason) {
    commandService.disable(id, reason);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/{id}/roles")
  public ResponseEntity<ApiResponse<UserDetailResponse>> replaceRoles(
      @PathVariable UUID id, @RequestBody ReplaceUserRolesRequest request) {
    return ResponseEntity.ok(ApiResponse.success(commandService.replaceRoles(id, request)));
  }

  @PutMapping("/{id}/team-scopes")
  public ResponseEntity<ApiResponse<UserDetailResponse>> replaceTeamScopes(
      @PathVariable UUID id, @RequestBody ReplaceUserTeamScopesRequest request) {
    return ResponseEntity.ok(ApiResponse.success(commandService.replaceTeamScopes(id, request)));
  }

  @GetMapping("/{id}/activity-history")
  public ResponseEntity<ApiResponse<UserActivityHistoryResponse>> activity(
      @PathVariable UUID id,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {
    return ResponseEntity.ok(
        ApiResponse.success(queryService.getActivityHistory(id, page, pageSize)));
  }
}
