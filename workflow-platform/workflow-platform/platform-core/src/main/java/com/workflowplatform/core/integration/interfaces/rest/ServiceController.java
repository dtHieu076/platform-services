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
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceDetailResponse;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.workflowplatform.core.integration.interfaces.rest.request.ListServicesRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceListItemResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;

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
    public ResponseEntity<ApiResponse<ServiceResponse>> register(@RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterServiceRequest request, HttpServletRequest httpServletRequest) {
        ActorPrincipal actor = actorContext.findCurrentActor()
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

        if (!actor.isPlatformAdmin()) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin có quyền đăng ký Service vệ tinh");
        }

        String clientIp = resolveClientIp(httpServletRequest);
        String userAgent = resolveUserAgent(httpServletRequest);

        var command = mapper.toCommand(environment, request, actor.id(), clientIp, userAgent);

        var view = register.execute(command);
        ServiceResponse response = mapper.toResponse(view);

        return ResponseEntity.created(URI.create("/api/v1/services/" + response.id())).body(ApiResponse.success(response));
    }

    @GetMapping("/availability")
    public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkAvailability(@RequestHeader("X-Environment") String environment,

            @RequestParam("serviceId") String serviceId) {
        var query = new CheckServiceAvailabilityQuery(environment, serviceId);

        var view = checkAvailability.execute(query);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkName(@RequestHeader("X-Environment") String environment,
            @RequestParam("name") String name) {
        if (name == null || name.isBlank()) {
            return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityResponse.duplicate("")));
        }
        UUID environmentId = environmentResolver.resolve(environment);
        boolean exists = serviceRepository.existsByEnvironmentAndName(environmentId, name.trim().toLowerCase());

        if (exists) {
            return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityResponse.duplicate(name.trim())));
        }
        return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityResponse.available(name.trim())));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ServiceListItemResponse>> list(@RequestHeader("X-Environment") String environment,
            @ModelAttribute ListServicesRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        var query = mapper.toQuery(environmentId, request);
        var view = list.execute(query);

        return ResponseEntity.ok(mapper.toPageResponse(view));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> get(@RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        var view = get.execute(new GetServiceByIdQuery(environment, id));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(@RequestHeader("X-Environment") String environment, @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success(lookup.execute(new LookupServicesQuery(environment, search, limit))));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> update(@RequestHeader("X-Environment") String environment,
            @PathVariable UUID id, @RequestBody UpdateServiceRequest request) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var command = mapper.toCommand(environment, id, request, actor.id());
        var view = update.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> activate(@RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var view = activate.execute(new ActivateServiceCommand(environment, id, null, actor.id()));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> deactivate(@RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var view = deactivate.execute(new DeactivateServiceCommand(environment, id, null, actor.id()));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        delete.execute(new DeleteServiceCommand(environment, id, null, actor.id()));
        return ResponseEntity.noContent().build();
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null)
            return "unknown";
        return Optional.ofNullable(request.getHeader("X-Forwarded-For")).filter(ip -> !ip.isBlank()).map(ip -> ip.split(",")[0].trim())
                .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
    }

    private String resolveUserAgent(HttpServletRequest request) {
        if (request == null)
            return "unknown";
        return Optional.ofNullable(request.getHeader("User-Agent")).filter(ua -> !ua.isBlank()).orElse("unknown");
    }
}
