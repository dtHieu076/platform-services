package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.mapper.*;
import com.workflowplatform.core.identityaccess.authentication.domain.policy.*;
import org.springframework.context.annotation.*;

@Configuration public class AuthenticationUseCaseConfig {
 @Bean AuthenticationViewMapper authenticationViewMapper(){return new AuthenticationViewMapper();} @Bean SsoConfigurationViewMapper ssoConfigurationViewMapper(){return new SsoConfigurationViewMapper();} @Bean TokenViewMapper tokenViewMapper(){return new TokenViewMapper();}
 @Bean LocalLoginPolicy localLoginPolicy(){return new LocalLoginPolicy();} @Bean BruteForceProtectionPolicy bruteForceProtectionPolicy(){return new BruteForceProtectionPolicy();} @Bean DisabledAccountPolicy disabledAccountPolicy(){return new DisabledAccountPolicy();} @Bean TokenRefreshPolicy tokenRefreshPolicy(){return new TokenRefreshPolicy();} @Bean LogoutPolicy logoutPolicy(){return new LogoutPolicy();} @Bean SsoConfigurationPolicy ssoConfigurationPolicy(){return new SsoConfigurationPolicy();} @Bean SsoAuthorizePolicy ssoAuthorizePolicy(){return new SsoAuthorizePolicy();} @Bean SsoCallbackPolicy ssoCallbackPolicy(){return new SsoCallbackPolicy();} @Bean SsoAutoProvisioningPolicy ssoAutoProvisioningPolicy(){return new SsoAutoProvisioningPolicy();}
}
