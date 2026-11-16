package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.organization.config.OrganizationMailProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SmtpTemplateRenderer {
  private final OrganizationMailProperties mailProperties;

  public RenderedEmail renderVerificationEmail(String displayName, String verifyUrl) {
    String namePlain = blank(displayName) ? "bạn" : displayName.trim();
    String safeName = escapeHtml(namePlain);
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
            .formatted(namePlain, verifyUrl);
    String bodyContent =
        """
        <p style="margin:0 0 18px;font-size:15px;line-height:1.7;color:#334155;">
          Xin chào <strong style="color:#14284b;">%s</strong>,
        </p>
        <p style="margin:0 0 22px;font-size:14px;line-height:1.7;color:#475569;">
          Cảm ơn bạn đã đăng ký sử dụng nền tảng <strong style="color:#14284b;">Nexura</strong>. Vui lòng xác nhận địa chỉ email để kích hoạt tài khoản và tự động khởi tạo workspace cá nhân của bạn.
        </p>
        <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:0 0 26px;background:#f8fafc;border:1px solid #dce2e9;border-left:4px solid #ea580c;border-radius:8px;">
          <tr>
            <td style="padding:16px 20px;">
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                <tr>
                  <td style="padding:4px 0;font-size:12px;color:#637083;width:120px;">Trạng thái</td>
                  <td style="padding:4px 0;font-size:13px;font-weight:600;color:#14284b;">Chờ xác thực email</td>
                </tr>
                <tr>
                  <td style="padding:4px 0;font-size:12px;color:#637083;">Hiệu lực liên kết</td>
                  <td style="padding:4px 0;font-size:13px;font-weight:600;color:#b6430e;">24 giờ</td>
                </tr>
              </table>
            </td>
          </tr>
        </table>
        %s
        %s
        """
            .formatted(
                safeName,
                renderCtaButton(safeUrl, "Xác thực email ngay"),
                renderFallbackUrl(safeUrl));
    String htmlBody =
        wrapLayout(
            "XÁC THỰC TÀI KHOẢN",
            "Kích hoạt tài khoản Nexura của bạn",
            "Chỉ một bước nữa để sẵn sàng vận hành workspace.",
            bodyContent);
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
    String bodyContent =
        """
        <p style="margin:0 0 18px;font-size:15px;line-height:1.7;color:#334155;">
          Xin chào,
        </p>
        <p style="margin:0 0 22px;font-size:14px;line-height:1.7;color:#475569;">
          <strong style="color:#14284b;">%s</strong> đã gửi lời mời bạn tham gia cộng tác trên workspace <strong style="color:#14284b;">%s</strong> tại nền tảng <strong style="color:#14284b;">Nexura</strong>.
        </p>
        <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:0 0 26px;background:#f8fafc;border:1px solid #dce2e9;border-left:4px solid #ea580c;border-radius:8px;">
          <tr>
            <td style="padding:18px 20px;">
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                <tr>
                  <td style="padding:5px 0;font-size:12px;color:#637083;width:120px;">Workspace</td>
                  <td style="padding:5px 0;font-size:14px;font-weight:700;color:#14284b;">%s</td>
                </tr>
                <tr>
                  <td style="padding:5px 0;font-size:12px;color:#637083;">Người mời</td>
                  <td style="padding:5px 0;font-size:13px;font-weight:600;color:#15243b;">%s</td>
                </tr>
                <tr>
                  <td style="padding:5px 0;font-size:12px;color:#637083;">Vai trò</td>
                  <td style="padding:5px 0;">
                    <span style="display:inline-block;padding:3px 10px;background:#fff7ed;border:1px solid #fed7aa;border-radius:999px;font-size:11px;font-weight:700;color:#b6430e;text-transform:uppercase;letter-spacing:0.04em;">%s</span>
                  </td>
                </tr>
                <tr>
                  <td style="padding:5px 0;font-size:12px;color:#637083;">Thời hạn</td>
                  <td style="padding:5px 0;font-size:13px;font-weight:600;color:#15243b;">7 ngày kể từ lúc gửi</td>
                </tr>
              </table>
            </td>
          </tr>
        </table>
        %s
        %s
        """
            .formatted(
                safeInviter,
                safeOrg,
                safeOrg,
                safeInviter,
                safeRole,
                renderCtaButton(safeUrl, "Chấp nhận lời mời"),
                renderFallbackUrl(safeUrl));
    String htmlBody =
        wrapLayout(
            "LỜI MỜI WORKSPACE",
            "Bạn được mời tham gia " + safeOrg,
            "Cùng kết nối quy trình và vận hành trên một không gian chung.",
            bodyContent);
    return new RenderedEmail(subject, htmlBody, textBody);
  }

  public RenderedEmail renderAccountCreatedNotice(String email, String loginUrl) {
    String safeEmail = escapeHtml(email);
    String safeUrl = escapeHtml(loginUrl);
    String subject = "[Nexura] Tài khoản của bạn đã sẵn sàng";
    String textBody =
        """
        Xin chào,
        Tài khoản Nexura của bạn (%s) đã được quản trị viên khởi tạo.
        Vui lòng đăng nhập tại: %s
        """
            .formatted(email, loginUrl);
    String bodyContent =
        """
        <p style="margin:0 0 18px;font-size:15px;line-height:1.7;color:#334155;">
          Xin chào,
        </p>
        <p style="margin:0 0 22px;font-size:14px;line-height:1.7;color:#475569;">
          Tài khoản <strong style="color:#14284b;">%s</strong> của bạn đã được quản trị viên khởi tạo trên hệ thống <strong style="color:#14284b;">Nexura</strong>.
        </p>
        %s
        %s
        """
            .formatted(
                safeEmail,
                renderCtaButton(safeUrl, "Đi tới đăng nhập"),
                renderFallbackUrl(safeUrl));
    String htmlBody =
        wrapLayout(
            "THÔNG BÁO TÀI KHOẢN",
            "Tài khoản Nexura đã sẵn sàng",
            "Bạn có thể đăng nhập để bắt đầu làm việc ngay.",
            bodyContent);
    return new RenderedEmail(subject, htmlBody, textBody);
  }

  private String wrapLayout(
      String eyebrow, String heroTitle, String heroSubtitle, String bodyHtml) {
    return """
    <!doctype html>
    <html lang="vi">
    <head>
      <meta charset="UTF-8" />
      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    </head>
    <body style="margin:0;padding:0;background-color:#eef2f6;font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#15243b;">
      <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background-color:#eef2f6;padding:32px 16px;">
        <tr>
          <td align="center">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:600px;background-color:#ffffff;border:1px solid #dce2e9;border-radius:14px;overflow:hidden;box-shadow:0 12px 32px rgba(20,40,75,0.08);">
              <!-- Top dual-tone bar -->
              <tr>
                <td style="height:5px;background:linear-gradient(90deg,#14284b 0%%,#14284b 62%%,#ea580c 62%%,#f97316 100%%);background-color:#14284b;font-size:0;line-height:0;">&nbsp;</td>
              </tr>
              <!-- Brand Header -->
              <tr>
                <td style="padding:20px 32px;background-color:#ffffff;border-bottom:1px solid #e9edf2;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                    <tr>
                      <td align="left" valign="middle">%s</td>
                      <td align="right" valign="middle">
                        <span style="display:inline-block;padding:4px 10px;border-radius:999px;background-color:#fff7ed;border:1px solid #fed7aa;color:#b6430e;font-size:10px;font-weight:700;letter-spacing:0.08em;">%s</span>
                      </td>
                    </tr>
                  </table>
                </td>
              </tr>
              <!-- Deep Navy Hero Banner -->
              <tr>
                <td style="padding:28px 32px;background:linear-gradient(135deg,#14284b 0%%,#1b355d 100%%);background-color:#14284b;">
                  <div style="width:32px;height:3px;background-color:#f97316;border-radius:2px;margin:0 0 14px;"></div>
                  <h1 style="margin:0 0 8px;font-size:23px;font-weight:700;line-height:1.3;color:#ffffff;">%s</h1>
                  <p style="margin:0;font-size:13px;line-height:1.6;color:#cbd5e1;">%s</p>
                </td>
              </tr>
              <!-- Body -->
              <tr>
                <td style="padding:32px 32px 28px;background-color:#ffffff;">
                  %s
                </td>
              </tr>
              <!-- Footer -->
              <tr>
                <td style="padding:20px 32px;background-color:#f8fafc;border-top:1px solid #e9edf2;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">
                    <tr>
                      <td style="font-size:11px;line-height:1.6;color:#637083;">
                        Email được gửi tự động từ hệ thống <strong style="color:#14284b;">Nexura</strong>. Vui lòng không trả lời email này.<br />
                        Nếu bạn không thực hiện hoặc không mong đợi yêu cầu này, hãy bỏ qua thư này một cách an toàn.
                      </td>
                    </tr>
                  </table>
                </td>
              </tr>
            </table>
          </td>
        </tr>
      </table>
    </body>
    </html>
    """
        .formatted(
            renderBrandHeader(),
            escapeHtml(eyebrow),
            heroTitle,
            escapeHtml(heroSubtitle),
            bodyHtml);
  }

  /**
   * Nếu có cấu hình platform.mail.logo-url (HTTPS công khai) thì hiển thị ảnh PNG; ngược lại dùng
   * Brand Mark bằng HTML/CSS thuần để 100% mail client hiển thị không bao giờ vỡ ảnh.
   */
  private String renderBrandHeader() {
    String logoUrl = mailProperties.logoUrl();
    if (logoUrl != null && logoUrl.startsWith("https://")) {
      return """
      <img src="%s" alt="NEXURA" width="170" height="38" style="display:block;border:0;outline:none;text-decoration:none;width:170px;height:38px;" />
      """
          .formatted(escapeHtml(logoUrl));
    }
    return """
    <table role="presentation" cellpadding="0" cellspacing="0">
      <tr>
        <td valign="middle" style="padding-right:10px;">
          <table role="presentation" cellpadding="0" cellspacing="0" style="width:32px;height:32px;background-color:#14284b;border-radius:8px;">
            <tr>
              <td align="center" valign="middle" style="width:32px;height:32px;">
                <span style="display:inline-block;width:12px;height:12px;background-color:#f97316;border:2px solid #ffffff;border-radius:999px;font-size:0;line-height:0;">&nbsp;</span>
              </td>
            </tr>
          </table>
        </td>
        <td valign="middle">
          <span style="font-size:19px;font-weight:800;letter-spacing:0.18em;color:#14284b;line-height:1;">NEXURA</span>
        </td>
      </tr>
    </table>
    """;
  }

  private String renderCtaButton(String safeUrl, String label) {
    return """
    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="margin:0 0 24px;">
      <tr>
        <td align="left">
          <a href="%s" style="display:inline-block;padding:14px 30px;background-color:#ea580c;border:1px solid #c2410c;border-radius:8px;color:#ffffff;font-size:14px;font-weight:700;text-decoration:none;letter-spacing:0.01em;">
            %s &rarr;
          </a>
        </td>
      </tr>
    </table>
    """
        .formatted(safeUrl, escapeHtml(label));
  }

  private String renderFallbackUrl(String safeUrl) {
    return """
    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background-color:#f8fafc;border:1px dashed #cbd5e1;border-radius:8px;">
      <tr>
        <td style="padding:14px 16px;">
          <p style="margin:0 0 6px;font-size:11px;font-weight:600;color:#637083;text-transform:uppercase;letter-spacing:0.04em;">
            Nếu nút bấm không hoạt động, hãy sao chép liên kết sau:
          </p>
          <p style="margin:0;font-size:12px;line-height:1.5;word-break:break-all;color:#b6430e;">
            <a href="%s" style="color:#b6430e;text-decoration:underline;">%s</a>
          </p>
        </td>
      </tr>
    </table>
    """
        .formatted(safeUrl, safeUrl);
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
