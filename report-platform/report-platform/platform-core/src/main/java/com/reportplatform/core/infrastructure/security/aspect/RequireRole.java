package com.reportplatform.core.infrastructure.security.aspect;

import com.reportplatform.core.admin.AdminUserEntity;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    AdminUserEntity.AdminRole value() default AdminUserEntity.AdminRole.OPERATOR;
}
