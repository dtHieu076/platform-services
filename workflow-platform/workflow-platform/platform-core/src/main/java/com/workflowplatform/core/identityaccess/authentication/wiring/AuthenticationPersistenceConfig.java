package com.workflowplatform.core.identityaccess.authentication.wiring;

import com.workflowplatform.core.identityaccess.authentication.application.mapper.SsoConfigurationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.LoginFailureRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter.JpaRefreshTokenRepositoryAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.RefreshTokenSessionJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.RefreshTokenSessionSpringDataRepository;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoConfigurationRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoLoginStateRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.integration.user.UserAuthenticationAccountAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.integration.user.UserAuthenticationAuthorizationAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter.JpaLoginFailureRepositoryAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter.JpaRevokedTokenRepositoryAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter.JpaSsoConfigurationRepositoryAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter.JpaSsoLoginStateRepositoryAdapter;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.SsoConfigurationJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.SsoLoginStateJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.LoginFailureSpringDataRepository;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.RevokedTokenSpringDataRepository;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.SsoConfigurationSpringDataRepository;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.SsoLoginStateSpringDataRepository;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lớp cấu hình Spring Bean (Wiring Config) quản lý việc khởi tạo và tiêm (inject) các Repository Adapter 
 * phục vụ cho lưu trữ dữ liệu (Persistence) của Module Authentication.
 */
@Configuration
public class AuthenticationPersistenceConfig {

    /**
     * Khởi tạo Adapter liên kết truy vấn tài khoản xác thực từ Module User.
     */
    @Bean
    AuthenticationAccountRepositoryPort authenticationAccountRepositoryPort(
            UserAccountRepositoryPort users
    ) {
        return new UserAuthenticationAccountAdapter(users);
    }

    /**
     * Khởi tạo Adapter liên kết truy vấn vai trò và phạm vi nhóm từ Module User.
     */
    @Bean
    AuthenticationAuthorizationPort authenticationAuthorizationPort(
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes
    ) {
        return new UserAuthenticationAuthorizationAdapter(roles, scopes);
    }

    /**
     * Khởi tạo Adapter quản lý kho lưu trữ các Token đã bị thu hồi (Blacklist).
     */
    @Bean
    RevokedTokenRepositoryPort revokedTokenRepositoryPort(
            RevokedTokenSpringDataRepository repository
    ) {
        return new JpaRevokedTokenRepositoryAdapter(repository);
    }

    /**
     * Khởi tạo Adapter ghi nhận lịch sử các lần đăng nhập thất bại.
     */
    @Bean
    LoginFailureRepositoryPort loginFailureRepositoryPort(
            LoginFailureSpringDataRepository repository
    ) {
        return new JpaLoginFailureRepositoryAdapter(repository);
    }

    /**
     * Khởi tạo Mapper chuyển đổi dữ liệu JPA cho cấu hình SSO.
     */
    @Bean
    SsoConfigurationJpaMapper ssoConfigurationJpaMapper() {
        return new SsoConfigurationJpaMapper();
    }

    /**
     * Khởi tạo Mapper chuyển đổi dữ liệu JPA cho trạng thái đăng nhập SSO.
     */
    @Bean
    SsoLoginStateJpaMapper ssoLoginStateJpaMapper() {
        return new SsoLoginStateJpaMapper();
    }

    /**
     * Khởi tạo Adapter quản lý cấu hình Đăng nhập đơn (SSO).
     */
    @Bean
    SsoConfigurationRepositoryPort ssoConfigurationRepositoryPort(
            SsoConfigurationSpringDataRepository repository,
            SsoConfigurationJpaMapper mapper,
            SsoConfigurationViewMapper viewMapper
    ) {
        return new JpaSsoConfigurationRepositoryAdapter(
                repository,
                mapper,
                viewMapper
        );
    }

    /**
     * Khởi tạo Adapter quản lý trạng thái phiên làm việc khi đăng nhập SSO.
     */
    @Bean
    SsoLoginStateRepositoryPort ssoLoginStateRepositoryPort(
            SsoLoginStateSpringDataRepository repository,
            SsoLoginStateJpaMapper mapper
    ) {
        return new JpaSsoLoginStateRepositoryAdapter(
                repository,
                mapper
        );
    }
    @Bean
    RefreshTokenSessionJpaMapper refreshTokenSessionJpaMapper() { return new RefreshTokenSessionJpaMapper(); }
    @Bean
    RefreshTokenRepositoryPort refreshTokenRepositoryPort(RefreshTokenSessionSpringDataRepository repository, RefreshTokenSessionJpaMapper mapper) { return new JpaRefreshTokenRepositoryAdapter(repository, mapper); }
}