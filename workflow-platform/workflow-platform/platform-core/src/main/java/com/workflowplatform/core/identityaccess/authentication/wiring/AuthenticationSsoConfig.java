package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.*; import com.workflowplatform.core.identityaccess.authentication.infrastructure.sso.*; import org.springframework.context.annotation.*;

@Configuration public class AuthenticationSsoConfig { @Bean SsoDiscoveryPort ssoDiscoveryPort(){return new OidcDiscoveryAdapter();} @Bean SsoTokenExchangePort ssoTokenExchangePort(){return new OidcTokenExchangeAdapter();} @Bean SsoIdTokenVerifierPort ssoIdTokenVerifierPort(){return new OidcIdTokenVerifierAdapter();} @Bean SsoUserProvisioningPort ssoUserProvisioningPort(){return new OidcUserProvisioningAdapter();} @Bean PkceGeneratorPort pkceGeneratorPort(){return new DefaultPkceGeneratorAdapter();} }
