package com.workflowplatform.core.identityaccess.user;

import com.workflowplatform.core.identityaccess.user.dto.request.UpdateMyProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.service.UserCommandService;
import com.workflowplatform.core.identityaccess.user.service.UserQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class MyProfileController {

  private final UserQueryService queryService;
  private final UserCommandService commandService;
  private final ActorContextPort actorContext;

  @GetMapping
  public ResponseEntity<ApiResponse<UserProfileResponse>> get() {
    return ResponseEntity.ok(ApiResponse.success(queryService.getMyProfile(currentUserId())));
  }

  @PutMapping
  public ResponseEntity<ApiResponse<UserProfileResponse>> update(
      @Valid @RequestBody UpdateMyProfileRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(commandService.updateMyProfile(currentUserId(), request)));
  }

  private UUID currentUserId() {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    if (!actor.isUser()) {
      throw BusinessException.of(
          ErrorCode.UNAUTHENTICATED, "Chỉ tài khoản người dùng mới truy cập được");
    }
    return actor.id();
  }
}
