package com.workflowplatform.core.identityaccess.authentication.application.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoConfiguration;

public final class SsoConfigurationViewMapper {
    public SsoConfigurationView toView(SsoConfiguration c) { return new SsoConfigurationView(true, c.enabled(), c.provider().name().toLowerCase(), c.issuerUrl().value(), mask(c.clientId().value())); }
    private String mask(String value) { return value == null || value.length() < 4 ? "****" : "****" + value.substring(value.length() - 4); }
}
