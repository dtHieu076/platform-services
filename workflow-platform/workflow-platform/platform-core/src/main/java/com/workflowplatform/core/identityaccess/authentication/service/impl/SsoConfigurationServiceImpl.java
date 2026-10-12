package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.dto.request.ConfigureSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.DisableSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.TestSsoConnectionRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConnectionTestResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.SsoConfigurationEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.SsoDiscoveryPort;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.policy.SsoConfigurationPolicy;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoConfigurationRepository;
import com.workflowplatform.core.identityaccess.authentication.service.SsoConfigurationService;
import com.workflowplatform.core.shared.port.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SsoConfigurationServiceImpl implements SsoConfigurationService {

  private final SsoConfigurationRepository configRepo;
  private final SsoDiscoveryPort discovery;
  private final AuthenticationAuditPort audit;
  private final SsoConfigurationPolicy policy;
  private final ClockPort clock;

  @Override
  @Transactional(readOnly = true)
  public SsoConfigurationResponse getConfig() {
    return AuthenticationMapper.toConfigResponse(
        configRepo.findFirstByOrderByUpdatedAtDesc().orElse(null));
  }

  @Override
  public SsoConfigurationResponse configure(ConfigureSsoRequest request) {
    policy.validate(request.testSucceeded(), request.confirmed());

    SsoConfigurationEntity config =
        configRepo
            .findFirstByOrderByUpdatedAtDesc()
            .orElseGet(
                () ->
                    SsoConfigurationEntity.create(
                        request.provider(),
                        request.issuerUrl(),
                        request.clientId(),
                        request.clientSecret(),
                        request.redirectUri(),
                        request.enabled(),
                        clock.now()));

    config.update(
        request.issuerUrl(),
        request.clientId(),
        request.clientSecret(),
        request.redirectUri(),
        request.enabled(),
        clock.now());

    SsoConfigurationEntity saved = configRepo.save(config);
    audit.ssoConfigured(null, saved.getProvider(), saved.getIssuerUrl());

    return AuthenticationMapper.toConfigResponse(saved);
  }

  @Override
  public SsoConfigurationResponse disable(DisableSsoRequest request) {
    SsoConfigurationEntity current = configRepo.findFirstByOrderByUpdatedAtDesc().orElseThrow();
    current.disable(clock.now());
    SsoConfigurationEntity saved = configRepo.save(current);
    audit.ssoDisabled(null, request.reason());
    return AuthenticationMapper.toConfigResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public SsoConnectionTestResponse testConnection(TestSsoConnectionRequest request) {
    var view = discovery.testDiscovery(request.issuerUrl());
    audit.ssoConnectionTested(request.issuerUrl(), view.success());
    return AuthenticationMapper.toConnectionTestResponse(
        view.success(), view.message(), view.latencyMs());
  }
}
