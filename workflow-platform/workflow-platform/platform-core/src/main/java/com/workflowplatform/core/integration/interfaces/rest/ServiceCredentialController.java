package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;
import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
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

  private final GenerateServiceCredentialUseCase generate;
  private final ListServiceCredentialsUseCase list;
  private final ServiceRestMapper mapper;
  private final ActorContextPort actorContext;

  @GetMapping
  public ResponseEntity<List<ServiceCredentialView>> list(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
    List<ServiceCredentialView> views =
        list.execute(new ListServiceCredentialsQuery(environment, serviceId));
    return ResponseEntity.ok(views);
  }

  @PostMapping
  public ResponseEntity<ApiResponse<CredentialCreatedView>> generate(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @Valid @RequestBody GenerateServiceCredentialRequest request) {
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

    var command = mapper.toCommand(environment, serviceId, request, actor.id());
    CredentialCreatedView view = generate.execute(command);

    URI location =
        URI.create("/api/v1/services/" + serviceId + "/credentials/" + view.credentialId());

    return ResponseEntity.created(location).body(ApiResponse.success(view));
  }
}
