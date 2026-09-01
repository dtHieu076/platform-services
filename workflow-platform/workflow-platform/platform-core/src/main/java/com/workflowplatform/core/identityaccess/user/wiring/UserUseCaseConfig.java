package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.identityaccess.user.application.mapper.UserProfileViewMapper;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.domain.policy.AdminPasswordResetPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserCreationPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserDisablePolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserPasswordPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserRolePolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserTeamScopePolicy;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserUseCaseConfig {

    @Bean
    public Clock userClock() {
        return Clock.systemUTC();
    }

    @Bean
    public UserViewMapper userViewMapper() {
        return new UserViewMapper();
    }

    @Bean
    public UserProfileViewMapper userProfileViewMapper() {
        return new UserProfileViewMapper();
    }

    @Bean
    public UserCreationPolicy userCreationPolicy() {
        return new UserCreationPolicy();
    }

    @Bean
    public UserDisablePolicy userDisablePolicy() {
        return new UserDisablePolicy();
    }

    @Bean
    public UserRolePolicy userRolePolicy() {
        return new UserRolePolicy();
    }

    @Bean
    public UserTeamScopePolicy userTeamScopePolicy() {
        return new UserTeamScopePolicy();
    }

    @Bean
    public UserPasswordPolicy userPasswordPolicy() {
        return new UserPasswordPolicy();
    }

    @Bean
    public AdminPasswordResetPolicy adminPasswordResetPolicy() {
        return new AdminPasswordResetPolicy();
    }
}
