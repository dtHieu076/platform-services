package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import java.util.List;

public interface ListServiceCredentialsUseCase {
    List<ServiceCredentialView> execute(ListServiceCredentialsQuery query);
}
