package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;
import com.workflowplatform.core.integration.application.port.in.ActivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.CheckServiceAvailabilityUseCase;
import com.workflowplatform.core.integration.application.port.in.DeactivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.DeleteServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.GetServiceByIdUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServicesUseCase;
import com.workflowplatform.core.integration.application.port.in.LookupServicesUseCase;
import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.UpdateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.query.CheckServiceAvailabilityQuery;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceAvailabilityView;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServiceListItemView;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.ListServicesRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceResponse;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class ServiceController {

  private final RegisterServiceUseCase register;
  private final UpdateServiceUseCase update;
  private final ActivateServiceUseCase activate;
  private final DeactivateServiceUseCase deactivate;
  private final DeleteServiceUseCase delete;
  private final ListServicesUseCase list;
  private final GetServiceByIdUseCase get;
  private final LookupServicesUseCase lookup;
  private final CheckServiceAvailabilityUseCase checkAvailability;
  private final ServiceRepositoryPort serviceRepository;
  private final EnvironmentResolverPort environmentResolver;
  private final ActorContextPort actorContext;
  private final ServiceRestMapper mapper;

  @PostMapping
  public ResponseEntity<ApiResponse<ServiceResponse>> register(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody RegisterServiceRequest request,
      HttpServletRequest httpServletRequest) {
    ActorPrincipal actor =
        actorContext
            .findCurrentActor()
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

    if (!actor.isPlatformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin có quyền đăng ký Service vệ tinh");
    }

    String clientIp = resolveClientIp(httpServletRequest);
    String userAgent = resolveUserAgent(httpServletRequest);

    var command = mapper.toCommand(environment, request, actor.id(), clientIp, userAgent);

    ServiceResponse response = mapper.toResponse(register.execute(command));

    return ResponseEntity.created(URI.create("/api/v1/services/" + response.id()))
        .body(ApiResponse.success(response));
  }

  @GetMapping("/availability")
  public ResponseEntity<ApiResponse<ServiceAvailabilityView>> checkAvailability(
      @RequestHeader("X-Environment") String environment,
      @RequestParam("serviceId") String serviceId) {
    ServiceAvailabilityView view =
        checkAvailability.execute(new CheckServiceAvailabilityQuery(environment, serviceId));

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping("/check-name")
  public ResponseEntity<ApiResponse<ServiceAvailabilityView>> checkName(
      @RequestHeader("X-Environment") String environment, @RequestParam("name") String name) {
    if (name == null || name.isBlank()) {
      return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityView.alreadyExists("")));
    }

    UUID environmentId = environmentResolver.resolve(environment);
    boolean exists =
        serviceRepository.existsByEnvironmentAndName(environmentId, name.trim().toLowerCase());

    ServiceAvailabilityView view =
        exists
            ? ServiceAvailabilityView.alreadyExists(name.trim())
            : ServiceAvailabilityView.available(name.trim());

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping
  public ResponseEntity<PageResponse<ServiceListItemView>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListServicesRequest request) {
    UUID environmentId = environmentResolver.resolve(environment);
    var query = mapper.toQuery(environmentId, request);
    var view = list.execute(query);

    return ResponseEntity.ok(mapper.toPageResponse(view));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ServiceDetailView>> get(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    ServiceDetailView view = get.execute(new GetServiceByIdQuery(environment, id));
    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping("/lookup")
  public ResponseEntity<ApiResponse<List<ServiceLookupView>>> lookup(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "20") int limit) {
    List<ServiceLookupView> views =
        lookup.execute(new LookupServicesQuery(environment, search, limit));
    return ResponseEntity.ok(ApiResponse.success(views));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<ServiceDetailView>> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateServiceRequest request) {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    var command = mapper.toCommand(environment, id, request, actor.id());
    ServiceDetailView view = update.execute(command);
    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @PostMapping("/{id}/activate")
  public ResponseEntity<ApiResponse<ServiceDetailView>> activate(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    ServiceDetailView view =
        activate.execute(new ActivateServiceCommand(environment, id, null, actor.id()));
    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @PostMapping("/{id}/deactivate")
  public ResponseEntity<ApiResponse<ServiceDetailView>> deactivate(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    ServiceDetailView view =
        deactivate.execute(new DeactivateServiceCommand(environment, id, null, actor.id()));
    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    ActorPrincipal actor = actorContext.requireCurrentActor();
    delete.execute(new DeleteServiceCommand(environment, id, null, actor.id()));
    return ResponseEntity.noContent().build();
  }

  private String resolveClientIp(HttpServletRequest request) {
    if (request == null) return "unknown";
    return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
        .filter(ip -> !ip.isBlank())
        .map(ip -> ip.split(",")[0].trim())
        .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
  }

  private String resolveUserAgent(HttpServletRequest request) {
    if (request == null) return "unknown";
    return Optional.ofNullable(request.getHeader("User-Agent"))
        .filter(ua -> !ua.isBlank())
        .orElse("unknown");
  }
}
