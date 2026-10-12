package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.dto.request.ConfigureSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.DisableSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.TestSsoConnectionRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConnectionTestResponse;
import java.util.UUID;

public interface SsoConfigurationService {

  SsoConfigurationResponse getConfig();

  SsoConfigurationResponse configure(ConfigureSsoRequest request);

  SsoConfigurationResponse disable(DisableSsoRequest request);

  SsoConnectionTestResponse testConnection(TestSsoConnectionRequest request);
}
