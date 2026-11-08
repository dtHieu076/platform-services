package com.workflowplatform.core.identityaccess.organization.service;

import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.ResendVerificationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailResponse;

public interface OrganizationSignupService {

  RegisterUserResponse register(RegisterUserRequest request);

  VerifyEmailResponse verifyEmail(VerifyEmailRequest request);

  void resendVerification(ResendVerificationRequest request);
}