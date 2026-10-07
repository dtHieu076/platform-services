package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/credentials")
public class ServiceCredentialController {

  private final GenerateServiceCredentialUseCase generate;
  private final ListServiceCredentialsUseCase list;
  private final ServiceRestMapper mapper;
  private final ActorContextPort actorContext;

  public ServiceCredentialController(
      GenerateServiceCredentialUseCase generate,
      ListServiceCredentialsUseCase list,
      ServiceRestMapper mapper,
      ActorContextPort actorContext) {
    this.generate = generate;
    this.list = list;
    this.mapper = mapper;
    this.actorContext = actorContext;
  }

  @GetMapping
  public ResponseEntity<?> list(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
    return ResponseEntity.ok(list.execute(new ListServiceCredentialsQuery(environment, serviceId)));
  }

  @PostMapping
  public ResponseEntity<
          ApiResponse<
              com.workflowplatform.core.integration.interfaces.rest.response
                  .CredentialCreatedResponse>>
      generate(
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
    var view = generate.execute(command);
    var response = mapper.toResponse(view);

    URI location =
        URI.create("/api/v1/services/" + serviceId + "/credentials/" + response.credentialId());

    return ResponseEntity.created(location).body(ApiResponse.success(response));
  }
}
