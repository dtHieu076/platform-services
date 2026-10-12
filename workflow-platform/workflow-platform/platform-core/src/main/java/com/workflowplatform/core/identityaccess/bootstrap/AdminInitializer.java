package com.workflowplatform.core.identityaccess.bootstrap;

import com.workflowplatform.core.identityaccess.bootstrap.dto.request.BootstrapAdministratorRequest;
import com.workflowplatform.core.identityaccess.bootstrap.dto.response.BootstrapAdministratorResponse;
import com.workflowplatform.core.identityaccess.bootstrap.service.BootstrapAdministratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

  private final BootstrapAdministratorService bootstrapAdministrator;

  @Value("${platform.security.admin.email}")
  private String adminEmail;

  @Value("${platform.security.admin.password}")
  private String adminPassword;

  @Value("${platform.security.admin.display-name}")
  private String adminDisplayName;

  @Override
  public void run(String... args) {
    BootstrapAdministratorResponse result =
        bootstrapAdministrator.bootstrap(
            new BootstrapAdministratorRequest(adminEmail, adminPassword, adminDisplayName));

    if (result.created()) {
      log.info("Khởi tạo tài khoản Admin mặc định hệ thống: {}", result.email());
    }

    if (result.platformAdminRoleAdded()) {
      log.info("Gán vai trò platform_admin cho tài khoản Admin thành công.");
    }
  }
}
