package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.Username;

import java.util.Optional;

public interface AdminRepository {
    Optional<Admin> findById(AdminId id);
    Optional<Admin> findByUsername(Username username);
    boolean existsByUsername(Username username);
    Admin save(Admin admin);
}
