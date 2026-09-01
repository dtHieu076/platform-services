package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoConfiguration;
import java.util.Optional;

public interface SsoConfigurationRepositoryPort {
    Optional<SsoConfiguration> findCurrent();
    SsoConfiguration save(SsoConfiguration configuration);
    SsoConfigurationView view();
}
