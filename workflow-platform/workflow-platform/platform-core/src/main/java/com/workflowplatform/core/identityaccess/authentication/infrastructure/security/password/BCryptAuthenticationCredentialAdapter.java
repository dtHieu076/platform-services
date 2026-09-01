package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.password;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationCredentialPort;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class BCryptAuthenticationCredentialAdapter implements AuthenticationCredentialPort { private final PasswordEncoder encoder; public BCryptAuthenticationCredentialAdapter(PasswordEncoder encoder) { this.encoder=encoder; } public boolean matches(String rawPassword, String passwordHash) { return encoder.matches(rawPassword,passwordHash); } public String hash(String rawPassword) { return encoder.encode(rawPassword); } }
