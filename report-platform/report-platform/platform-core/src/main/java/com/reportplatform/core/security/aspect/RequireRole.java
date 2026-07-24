package com.reportplatform.core.security.aspect;

import com.reportplatform.core.security.model.SecurityRole;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    SecurityRole value() default SecurityRole.OPERATOR;
}