package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.CheckServiceAvailabilityUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.CheckServiceAvailabilityQuery;
import com.workflowplatform.core.integration.application.view.ServiceAvailabilityView;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public final class CheckServiceAvailabilityHandler implements CheckServiceAvailabilityUseCase {

    private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]{3,64}$");

    private final EnvironmentResolverPort environments;
    private final ServiceQueryPort services;

    public CheckServiceAvailabilityHandler(EnvironmentResolverPort environments, ServiceQueryPort services) {
        this.environments = Objects.requireNonNull(environments, "environments");

        this.services = Objects.requireNonNull(services, "services");
    }

    @Override
    public ServiceAvailabilityView execute(CheckServiceAvailabilityQuery query) {
        Objects.requireNonNull(query, "query");

        String serviceId = query.serviceId().trim().toLowerCase();

        if (!SERVICE_ID_PATTERN.matcher(serviceId).matches()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Service ID phải có từ 3 đến 64 ký tự " + "và chỉ chứa chữ thường, số, " + "dấu gạch dưới hoặc gạch ngang");
        }

        UUID environmentId = environments.resolve(query.environment());

        boolean exists = services.existsByEnvironmentAndServiceId(environmentId, serviceId);

        return exists ? ServiceAvailabilityView.alreadyExists(serviceId) : ServiceAvailabilityView.available(serviceId);
    }
}