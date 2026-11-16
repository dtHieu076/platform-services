package com.workflowplatform.core.identityaccess.organization.service.impl;

import org.springframework.stereotype.Component;

@Component
public class SmtpTemplateRenderer {
  public RenderedEmail renderVerificationEmail(String displayName, String verifyUrl) {
    String safeName = escapeHtml(blank(displayName) ? "bạn" : displayName.trim());
    String safeUrl = escapeHtml(verifyUrl);
    String subject = "[Nexura] Xác thực địa chỉ email của bạn";
    String textBody =
        """
        Xin chào %s,
        Cảm ơn bạn đã đăng ký tài khoản Nexura.
        Vui lòng mở liên kết dưới đây trong vòng 24 giờ để hoàn tất xác thực email và khởi tạo workspace:
        %s
        Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email này.
        """
            .formatted(blank(displayName) ? "bạn" : displayName.trim(), verifyUrl);
    String htmlBody =
        """
        <!doctype html>
        <html lang="vi">
        <body style="margin:0;padding:24px;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;color:#15243b;">
          <div style="max-width:560px;margin:0 auto;background:#ffffff;border:1px solid #dce2e9;border-radius:12px;padding:32px;">
            <div style="font-size:18px;font-weight:700;letter-spacing:0.08em;color:#14284b;margin-bottom:20px;">NEXURA</div>
            <h2 style="margin:0 0 12px;font-size:20px;color:#15243b;">Xác thực địa chỉ email</h2>
            <p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#475569;">
              Xin chào <strong>%s</strong>, vui lòng nhấn nút bên dưới để xác thực email và kích hoạt workspace cá nhân của bạn. Liên kết có hiệu lực trong <strong>24 giờ</strong>.
            </p>
            <p style="margin:24px 0;">
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#14284b;color:#ffffff;text-decoration:none;border-radius:7px;font-size:14px;font-weight:600;">
                Xác thực email
              </a>
            </p>
            <p style="margin:0 0 8px;font-size:12px;color:#637083;">Nếu nút không hoạt động, hãy sao chép đường dẫn sau vào trình duyệt:</p>
            <p style="margin:0;font-size:12px;word-break:break-all;color:#b6430e;">%s</p>
          </div>
        </body>
        </html>
        """
            .formatted(safeName, safeUrl, safeUrl);
    return new RenderedEmail(subject, htmlBody, textBody);
  }

  public RenderedEmail renderInvitationEmail(
      String organizationName, String inviterDisplayName, String role, String acceptUrl) {
    String orgPlain = blank(organizationName) ? "Workspace" : organizationName.trim();
    String inviterPlain = blank(inviterDisplayName) ? "Quản trị viên" : inviterDisplayName.trim();
    String roleLabel = "owner".equalsIgnoreCase(role) ? "Owner" : "Member";
    String safeOrg = escapeHtml(orgPlain);
    String safeInviter = escapeHtml(inviterPlain);
    String safeRole = escapeHtml(roleLabel);
    String safeUrl = escapeHtml(acceptUrl);
    String subject = "[Nexura] Lời mời tham gia workspace " + orgPlain;
    String textBody =
        """
        Xin chào,
        %s đã mời bạn tham gia workspace "%s" trên Nexura với vai trò %s.
        Vui lòng mở liên kết dưới đây trong vòng 7 ngày để chấp nhận lời mời:
        %s
        Nếu bạn không mong đợi lời mời này, bạn có thể bỏ qua email này.
        """
            .formatted(inviterPlain, orgPlain, roleLabel, acceptUrl);
    String htmlBody =
        """
        <!doctype html>
        <html lang="vi">
        <body style="margin:0;padding:24px;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;color:#15243b;">
          <div style="max-width:560px;margin:0 auto;background:#ffffff;border:1px solid #dce2e9;border-radius:12px;padding:32px;">
            <div style="font-size:18px;font-weight:700;letter-spacing:0.08em;color:#14284b;margin-bottom:20px;">NEXURA</div>
            <h2 style="margin:0 0 12px;font-size:20px;color:#15243b;">Lời mời tham gia workspace</h2>
            <p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#475569;">
              <strong>%s</strong> đã mời bạn tham gia workspace <strong>%s</strong> với vai trò <strong>%s</strong>. Lời mời có hiệu lực trong <strong>7 ngày</strong>.
            </p>
            <p style="margin:24px 0;">
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#14284b;color:#ffffff;text-decoration:none;border-radius:7px;font-size:14px;font-weight:600;">
                Chấp nhận lời mời
              </a>
            </p>
            <p style="margin:0 0 8px;font-size:12px;color:#637083;">Nếu nút không hoạt động, hãy sao chép đường dẫn sau vào trình duyệt:</p>
            <p style="margin:0;font-size:12px;word-break:break-all;color:#b6430e;">%s</p>
          </div>
        </body>
        </html>
        """
            .formatted(safeInviter, safeOrg, safeRole, safeUrl, safeUrl);
    return new RenderedEmail(subject, htmlBody, textBody);
  }

  public RenderedEmail renderAccountCreatedNotice(String email, String loginUrl) {
    String safeEmail = escapeHtml(email);
    String safeUrl = escapeHtml(loginUrl);
    String subject = "[Nexura] Tài khoản của bạn đã được tạo";
    String textBody =
        """
        Xin chào,
        Tài khoản Nexura của bạn (%s) đã được quản trị viên khởi tạo.
        Vui lòng đăng nhập tại: %s
        """
            .formatted(email, loginUrl);
    String htmlBody =
        """
        <!doctype html>
        <html lang="vi">
        <body style="margin:0;padding:24px;background:#f4f6f9;font-family:'Segoe UI',Arial,sans-serif;color:#15243b;">
          <div style="max-width:560px;margin:0 auto;background:#ffffff;border:1px solid #dce2e9;border-radius:12px;padding:32px;">
            <div style="font-size:18px;font-weight:700;letter-spacing:0.08em;color:#14284b;margin-bottom:20px;">NEXURA</div>
            <h2 style="margin:0 0 12px;font-size:20px;color:#15243b;">Tài khoản đã sẵn sàng</h2>
            <p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#475569;">
              Tài khoản <strong>%s</strong> đã được quản trị viên tạo trên Nexura. Bạn có thể đăng nhập bằng đường dẫn bên dưới.
            </p>
            <p style="margin:24px 0;">
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#14284b;color:#ffffff;text-decoration:none;border-radius:7px;font-size:14px;font-weight:600;">
                Đi tới đăng nhập
              </a>
            </p>
          </div>
        </body>
        </html>
        """
            .formatted(safeEmail, safeUrl);
    return new RenderedEmail(subject, htmlBody, textBody);
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }

  private static String escapeHtml(String input) {
    if (input == null) {
      return "";
    }
    return input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }

  public record RenderedEmail(String subject, String htmlBody, String textBody) {}
}
