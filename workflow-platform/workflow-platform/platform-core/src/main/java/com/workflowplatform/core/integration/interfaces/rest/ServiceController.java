package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;
import com.workflowplatform.core.integration.application.port.in.ActivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.DeactivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.DeleteServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.GetServiceByIdUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServicesUseCase;
import com.workflowplatform.core.integration.application.port.in.LookupServicesUseCase;
import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.port.in.UpdateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServicePageResponse;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    private final ServiceRepositoryPort serviceRepository;
    private final EnvironmentResolverPort environmentResolver;
    private final ActorContextPort actorContext;
    private final ServiceRestMapper mapper;

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> register(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterServiceRequest request,
            HttpServletRequest httpServletRequest) {
        
        // 1. Kiểm tra xác thực & thẩm quyền Platform Admin (BR-002, UC-SM-01 E1, E2)
        ActorPrincipal actor = actorContext.findCurrentActor()
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

        if (!actor.isPlatformAdmin()) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin mới có quyền đăng ký Service vệ tinh");
        }

        String clientIp = resolveClientIp(httpServletRequest);
        String userAgent = resolveUserAgent(httpServletRequest);

        var command = mapper.toCommand(environment, request, actor.id(), clientIp, userAgent);
        var view = register.execute(command);

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkName(
            @RequestHeader("X-Environment") String environment,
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
    public ResponseEntity<ApiResponse<ServicePageResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String search) {
        var view = list.execute(new ListServicesQuery(environment, page, pageSize, search, null, null, null));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> get(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        var view = get.execute(new GetServiceByIdQuery(environment, id));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success(lookup.execute(new LookupServicesQuery(environment, search, limit))));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> update(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestBody UpdateServiceRequest request) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var command = mapper.toCommand(environment, id, request, actor.id());
        var view = update.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> activate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var view = activate.execute(new ActivateServiceCommand(environment, id, null, actor.id()));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> deactivate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        var view = deactivate.execute(new DeactivateServiceCommand(environment, id, null, actor.id()));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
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
