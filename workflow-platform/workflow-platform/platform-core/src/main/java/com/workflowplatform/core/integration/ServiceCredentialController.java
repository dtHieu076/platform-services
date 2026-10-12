package com.workflowplatform.core.integration;

import com.workflowplatform.core.integration.dto.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.dto.response.CredentialCreatedResponse;
import com.workflowplatform.core.integration.dto.response.ServiceCredentialResponse;
import com.workflowplatform.core.integration.service.ServiceCredentialService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/credentials")
@RequiredArgsConstructor
public class ServiceCredentialController {

  private final ServiceCredentialService credentialService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  @GetMapping
  public ResponseEntity<List<ServiceCredentialResponse>> list(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(credentialService.list(environmentId, serviceId));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<CredentialCreatedResponse>> generate(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @Valid @RequestBody GenerateServiceCredentialRequest request) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);

    CredentialCreatedResponse view =
        credentialService.generate(environmentId, serviceId, request, actor.id());

    return ResponseEntity.created(
            URI.create("/api/v1/services/" + serviceId + "/credentials/" + view.credentialId()))
        .body(ApiResponse.success(view));
  }

  private ActorPrincipal requirePlatformAdmin() {
    ActorPrincipal actor =
        actorContext
            .findCurrentActor()
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

    if (!actor.isPlatformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED,
          "Chỉ Platform Admin có quyền cấp credential cho Service vệ tinh");
    }
    return actor;
  }
}
