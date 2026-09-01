package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.mapper.ServiceCredentialViewMapper;
import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import java.util.List;

public final class ListServiceCredentialsHandler implements ListServiceCredentialsUseCase {
    private final ServiceCredentialRepositoryPort credentials;
    private final ServiceCredentialViewMapper mapper;

    public ListServiceCredentialsHandler(ServiceCredentialRepositoryPort credentials, ServiceCredentialViewMapper mapper) {
        this.credentials = credentials;
        this.mapper = mapper;
    }

    @Override
    public List<ServiceCredentialView> execute(ListServiceCredentialsQuery query) {
        return credentials.findByServiceId(query.serviceId()).stream().map(mapper::toView).toList();
    }
}
