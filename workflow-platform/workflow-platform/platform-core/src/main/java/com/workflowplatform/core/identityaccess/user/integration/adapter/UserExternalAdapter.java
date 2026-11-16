package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.organization.config.OrganizationMailProperties;
import com.workflowplatform.core.identityaccess.organization.service.impl.SmtpTemplateRenderer;
import com.workflowplatform.core.identityaccess.user.integration.port.UserExternalPort;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserExternalAdapter implements UserExternalPort {

  private final ObjectProvider<JavaMailSender> mailSenderProvider;
  private final OrganizationMailProperties mailProperties;
  private final SmtpTemplateRenderer renderer;

  @Override
  public void sendInvitation(UUID userId, String email) {
    JavaMailSender sender = mailSenderProvider.getIfAvailable();
    String loginUrl = mailProperties.frontendBaseUrl() + "/login";
    if (!mailProperties.enabled() || sender == null) {
      log.info(
          "user_invitation_mail_skipped userId={} email={} loginUrl={}", userId, email, loginUrl);
      return;
    }
    try {
      var rendered = renderer.renderAccountCreatedNotice(email, loginUrl);
      MimeMessage msg = sender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(msg, true, StandardCharsets.UTF_8.name());
      helper.setFrom(mailProperties.from(), mailProperties.fromName());
      helper.setTo(email);
      helper.setSubject(rendered.subject());
      helper.setText(rendered.textBody(), rendered.htmlBody());
      sender.send(msg);
    } catch (Exception ex) {
      log.error("user_invitation_mail_failed email={} reason={}", email, ex.getMessage(), ex);
    }
  }

  @Override
  public boolean ownsActiveProcessDefinition(UUID userId) {
    // TODO: lookup ownership trong workflow module
    return false;
  }
}
