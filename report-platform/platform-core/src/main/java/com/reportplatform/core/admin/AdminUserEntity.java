package com.reportplatform.core.admin;

import com.reportplatform.core.common.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "admin_user")
public class AdminUserEntity extends BaseEntity {

    @Column(name = "username", length = 64, nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", length = 255, nullable = false)
    private String passwordHash;

    @Column(name = "role", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AdminRole role;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private AdminStatus status;

    public enum AdminRole {
        SUPER_ADMIN, OPERATOR
    }

    public enum AdminStatus {
        ACTIVE, DISABLED
    }
}
