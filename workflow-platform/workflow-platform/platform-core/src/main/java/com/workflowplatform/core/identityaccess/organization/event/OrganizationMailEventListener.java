package com.workflowplatform.core.identityaccess.organization.event;

import com.workflowplatform.core.identityaccess.organization.config.OrganizationMailProperties;
import com.workflowplatform.core.identityaccess.organization.event.OrganizationMailEvents.InvitationMailRequested;
import com.workflowplatform.core.identityaccess.organization.event.OrganizationMailEvents.VerificationMailRequested;
import com.workflowplatform.core.identityaccess.organization.service.impl.SmtpTemplateRenderer;
import com.workflowplatform.core.identityaccess.organization.service.impl.SmtpTemplateRenderer.RenderedEmail;
import jakarta.mail.internet.MimeMessage;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrganizationMailEventListener {

  private final ObjectProvider<JavaMailSender> mailSenderProvider;
  private final OrganizationMailProperties properties;
  private final SmtpTemplateRenderer renderer;

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onVerificationRequested(VerificationMailRequested event) {
    String url =
        properties.frontendBaseUrl()
            + "/verify-email?token="
            + URLEncoder.encode(event.rawToken(), StandardCharsets.UTF_8);
    RenderedEmail rendered = renderer.renderVerificationEmail(event.displayName(), url);
    deliver("verification", event.email(), url, rendered);
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onInvitationRequested(InvitationMailRequested event) {
    String url =
        properties.frontendBaseUrl()
            + "/accept-invitation?token="
            + URLEncoder.encode(event.rawToken(), StandardCharsets.UTF_8);
    RenderedEmail rendered =
        renderer.renderInvitationEmail(
            event.organizationName(), event.inviterDisplayName(), event.role(), url);
    deliver("invitation", event.email(), url, rendered);
  }

  private void deliver(String type, String to, String actionUrl, RenderedEmail email) {
    JavaMailSender sender = mailSenderProvider.getIfAvailable();
    if (!properties.enabled() || sender == null) {
      log.info(
          "email_dispatch_skipped type={} enabled={} hasSender={} recipient={} actionUrl={}",
          type,
          properties.enabled(),
          sender != null,
          to,
          actionUrl);
      return;
    }
    try {
      MimeMessage mimeMessage = sender.createMimeMessage();
      MimeMessageHelper helper =
          new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
      helper.setFrom(properties.from(), properties.fromName());
      helper.setTo(to);
      helper.setSubject(email.subject());
      helper.setText(email.textBody(), email.htmlBody());
      sender.send(mimeMessage);
      log.info("email_dispatched_smtp type={} recipient={}", type, to);
    } catch (Exception ex) {
      log.error(
          "email_dispatch_failed type={} recipient={} reason={}", type, to, ex.getMessage(), ex);
    }
  }
}
