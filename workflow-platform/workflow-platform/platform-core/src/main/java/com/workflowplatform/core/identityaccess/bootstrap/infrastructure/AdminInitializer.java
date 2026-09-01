package com.workflowplatform.core.identityaccess.bootstrap.infrastructure;

import com.workflowplatform.core.identityaccess.bootstrap.application.command.BootstrapAdministratorCommand;
import com.workflowplatform.core.identityaccess.bootstrap.application.port.in.BootstrapAdministratorUseCase;
import com.workflowplatform.core.identityaccess.bootstrap.application.view.BootstrapAdministratorView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final BootstrapAdministratorUseCase bootstrapAdministrator;

    @Value("${platform.security.admin.email}")
    private String adminEmail;

    @Value("${platform.security.admin.password}")
    private String adminPassword;

    @Value("${platform.security.admin.display-name}")
    private String adminDisplayName;

    @Override
    public void run(String... args) {
        BootstrapAdministratorView result = bootstrapAdministrator.bootstrap(
                new BootstrapAdministratorCommand(
                        adminEmail,
                        adminPassword,
                        adminDisplayName));

        if (result.created()) {
            log.info(
                    "Khởi tạo tài khoản Admin mặc định hệ thống: {}",
                    result.email());
        }

        if (result.platformAdminRoleAdded()) {
            log.info(
                    "Gán vai trò platform_admin cho tài khoản Admin thành công.");
        }
    }
}
