package com.recycleconnect.services;

import com.recycleconnect.config.AppConfig;
import com.recycleconnect.models.User;
import com.recycleconnect.repositories.ContactAndEmailRepository;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EmailService implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final AppConfig appConfig;
    private final ContactAndEmailRepository repo;
    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "rc-email-worker");
        t.setDaemon(true);
        return t;
    });

    public EmailService(AppConfig appConfig, ContactAndEmailRepository repo) {
        this.appConfig = appConfig;
        this.repo = repo;
    }

    public boolean isSmtpEnabled() {
        return appConfig.isSmtpEnabled();
    }

    public void sendVerificationEmail(User user, String rawToken, String otpCode) {
        String verifyUrl = appConfig.getFrontendOrigin() + "/verify-email?token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        String html = buildBrandedTemplate(
                "Verify Your RecycleConnect Email",
                "Hello " + escape(user.getFullName()) + ",",
                """
                <p>Welcome to <strong>RecycleConnect Ethiopia</strong>! Please confirm your email address using the 6-digit verification code below, or click the verification button.</p>
                <div style="margin:20px 0;padding:16px;border-radius:12px;background:#ecfdf5;border:1px solid #a7f3d0;text-align:center;">
                  <div style="font-size:12px;text-transform:uppercase;letter-spacing:1px;color:#065f46;font-weight:700;">Your Verification Code</div>
                  <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#064e3b;margin-top:6px;">""" + escape(otpCode) + """
                  </div>
                </div>
                <p style="font-size:13px;color:#475569;">This verification link and code expire in 24 hours.</p>
                """,
                verifyUrl,
                "Verify Email Address"
        );
        sendAsync(user.getEmail(), "Verify your RecycleConnect account (" + otpCode + ")", "EMAIL_VERIFICATION", html);
    }

    public void sendWelcomeVerifiedEmail(User user) {
        String dashUrl = appConfig.getFrontendOrigin() + "/dashboard/profile";
        String html = buildBrandedTemplate(
                "Email Verified Successfully",
                "Congratulations " + escape(user.getFullName()) + ",",
                """
                <p>Your email address <strong>""" + escape(user.getEmail()) + """
                </strong> is now verified! You have earned <strong>+25 Eco-Points</strong> and unlocked full verified messaging and trading alerts across Ethiopia's circular marketplace.</p>
                """,
                dashUrl,
                "Open Your Dashboard"
        );
        sendAsync(user.getEmail(), "Your RecycleConnect email is verified", "EMAIL_VERIFIED_WELCOME", html);
    }

    public void sendTwoFactorCodeEmail(User user, String otpCode) {
        String html = buildBrandedTemplate(
                "Two-Factor Authentication (2FA) Code",
                "Hello " + escape(user.getFullName()) + ",",
                """
                <p>A sign-in attempt was initiated on your RecycleConnect account. Enter this one-time 6-digit security code to finish logging in:</p>
                <div style="margin:20px 0;padding:16px;border-radius:12px;background:#f0fdf4;border:1px solid #bbf7d0;text-align:center;">
                  <div style="font-size:12px;text-transform:uppercase;letter-spacing:1px;color:#166534;font-weight:700;">One-Time Login Code</div>
                  <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#14532d;margin-top:6px;">""" + escape(otpCode) + """
                  </div>
                </div>
                <p style="font-size:13px;color:#475569;">This code expires in 10 minutes. If you did not request this sign-in, please reset your password immediately.</p>
                """,
                appConfig.getFrontendOrigin() + "/login",
                "Return to Sign In"
        );
        sendSyncOrLog(user.getEmail(), "RecycleConnect 2FA Security Code: " + otpCode, "TWO_FACTOR_OTP", html);
    }

    public void sendPasswordResetEmail(User user, String rawToken) {
        String resetUrl = appConfig.getFrontendOrigin() + "/reset-password?token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        String html = buildBrandedTemplate(
                "Reset Your Password",
                "Hello " + escape(user.getFullName()) + ",",
                """
                <p>We received a request to reset the password for your RecycleConnect account. Click the button below to choose a new password, or paste the token manually on the Reset Password page.</p>
                <div style="margin:16px 0;padding:12px;border-radius:10px;background:#f8fafc;border:1px solid #e2e8f0;font-family:monospace;font-size:12px;word-break:break-all;color:#0f172a;">
                  """ + escape(rawToken) + """
                </div>
                <p style="font-size:13px;color:#475569;">This link expires in 30 minutes. If you didn't ask to reset your password, you can safely ignore this message.</p>
                """,
                resetUrl,
                "Reset My Password"
        );
        sendAsync(user.getEmail(), "RecycleConnect Password Reset Instructions", "PASSWORD_RESET", html);
    }

    public void sendSecurityAlertEmail(User user, String heading, String details) {
        String html = buildBrandedTemplate(
                heading,
                "Hello " + escape(user.getFullName()) + ",",
                "<p>" + escape(details) + "</p>",
                appConfig.getFrontendOrigin() + "/dashboard/profile",
                "Review Security Settings"
        );
        sendAsync(user.getEmail(), "RecycleConnect Security Alert: " + heading, "SECURITY_ALERT", html);
    }

    public void sendContactFormEmails(long inquiryId, String senderName, String senderEmail, String phone,
                                      String category, String subject, String message) {
        String supportInbox = appConfig.getSupportInboxEmail();
        if (supportInbox != null && !supportInbox.isBlank()) {
            String inboxHtml = buildBrandedTemplate(
                    "New Contact Inquiry #" + inquiryId,
                    "RecycleConnect Support Team,",
                    "<p><strong>From:</strong> " + escape(senderName) + " (" + escape(senderEmail) + ")</p>"
                            + (phone != null && !phone.isBlank() ? "<p><strong>Phone:</strong> " + escape(phone) + "</p>" : "")
                            + "<p><strong>Topic:</strong> " + escape(category) + "</p>"
                            + "<p><strong>Subject:</strong> " + escape(subject) + "</p>"
                            + "<div style=\"margin-top:12px;padding:14px;background:#f8fafc;border-left:4px solid #15803d;border-radius:6px;\">"
                            + escape(message).replace("\n", "<br/>") + "</div>",
                    appConfig.getFrontendOrigin() + "/dashboard/admin/ecosystem",
                    "Reply in Admin Console"
            );
            sendAsync(supportInbox, "[Contact #" + inquiryId + "] " + subject, "CONTACT_INBOX", inboxHtml);
        }

        String ackHtml = buildBrandedTemplate(
                "We Received Your Message (#" + inquiryId + ")",
                "Hello " + escape(senderName) + ",",
                """
                <p>Thank you for contacting <strong>RecycleConnect Ethiopia</strong>. Our team has received your inquiry regarding <strong>""" + escape(subject) + """
                </strong> and will reply to your email shortly.</p>
                <div style="margin-top:12px;padding:12px;background:#f8fafc;border-radius:8px;font-size:13px;color:#475569;">
                """ + escape(message).replace("\n", "<br/>") + "</div>",
                appConfig.getFrontendOrigin() + "/market-hub",
                "Explore RecycleConnect"
        );
        sendAsync(senderEmail, "RecycleConnect Support Confirmation (#" + inquiryId + ")", "CONTACT_ACK", ackHtml);
    }

    public void sendContactReplyEmail(String recipientEmail, String recipientName, String originalSubject, String replyBody) {
        String html = buildBrandedTemplate(
                "Response to Your RecycleConnect Inquiry",
                "Hello " + escape(recipientName) + ",",
                "<p>Our support team responded to your message regarding <strong>" + escape(originalSubject) + "</strong>:</p>"
                        + "<div style=\"margin:16px 0;padding:14px;background:#ecfdf5;border-left:4px solid #15803d;border-radius:6px;color:#064e3b;\">"
                        + escape(replyBody).replace("\n", "<br/>") + "</div>",
                appConfig.getFrontendOrigin() + "/contact",
                "Contact Us Again"
        );
        sendAsync(recipientEmail, "Re: " + originalSubject + " — RecycleConnect Support", "CONTACT_REPLY", html);
    }

    public void sendNotificationEmail(long userId, String type, String title, String message, String ctaPath) {
        Map<String, Object> target = repo.findUserNotificationTarget(userId);
        if (target == null) {
            return;
        }
        Object enabled = target.get("email_notifications_enabled");
        if (enabled instanceof Boolean b && !b) {
            return;
        }
        String email = target.get("email") != null ? target.get("email").toString() : null;
        String fullName = target.get("full_name") != null ? target.get("full_name").toString() : "Partner";
        if (email == null || email.isBlank()) {
            return;
        }
        String link = appConfig.getFrontendOrigin() + (ctaPath != null && !ctaPath.isBlank() ? ctaPath : "/dashboard/notifications");
        String html = buildBrandedTemplate(
                title,
                "Hello " + escape(fullName) + ",",
                "<p>" + escape(message) + "</p>"
                        + "<p style=\"font-size:12px;color:#64748b;margin-top:12px;\">Notification category: <strong>" + escape(type) + "</strong></p>",
                link,
                "View on RecycleConnect"
        );
        sendAsync(email, "[RecycleConnect] " + title, "EVENT_" + type, html);
    }

    public void sendMaterialPostedEmail(long ownerId, long materialId, String title, String city, String qtyUnit) {
        String path = "/materials/" + materialId;
        sendNotificationEmail(
                ownerId,
                "MATERIAL_POSTED",
                "Listing Published: " + title,
                "Your recyclable material listing \"" + title + "\" (" + qtyUnit + " in " + city + ") is now live on the RecycleConnect marketplace and visible to collectors and verified recycling companies.",
                path
        );
    }

    public String sendDirectTestEmail(String toEmail, String subject, String bodyText) {
        String html = buildBrandedTemplate(
                subject,
                "RecycleConnect SMTP Verification,",
                "<p>" + escape(bodyText) + "</p>",
                appConfig.getFrontendOrigin(),
                "Open RecycleConnect"
        );
        return sendSyncOrLog(toEmail, subject, "ADMIN_TEST_EMAIL", html);
    }

    public void sendAsync(String toEmail, String subject, String templateType, String htmlBody) {
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }
        executor.submit(() -> sendSyncOrLog(toEmail, subject, templateType, htmlBody));
    }

    public String sendSyncOrLog(String toEmail, String subject, String templateType, String htmlBody) {
        if (toEmail == null || toEmail.isBlank()) {
            return "SKIPPED_INVALID";
        }
        if (!appConfig.isSmtpEnabled()) {
            repo.logEmailDelivery(toEmail, subject, templateType, "SKIPPED_DISABLED", "SMTP_ENABLED is false");
            return "SKIPPED_DISABLED";
        }
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.host", appConfig.getSmtpHost());
            props.put("mail.smtp.port", String.valueOf(appConfig.getSmtpPort()));
            props.put("mail.smtp.ssl.trust", appConfig.getSmtpHost());
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");
            props.put("mail.smtp.writetimeout", "10000");

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(appConfig.getSmtpUsername(), appConfig.getSmtpPassword());
                }
            });

            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(appConfig.getSmtpFromEmail(), appConfig.getSmtpFromName(), "UTF-8"));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail, false));
            msg.setSubject(subject, "UTF-8");
            msg.setContent(htmlBody, "text/html; charset=UTF-8");
            Transport.send(msg);

            repo.logEmailDelivery(toEmail, subject, templateType, "SENT", null);
            log.info("Email [{}] delivered to {}", templateType, toEmail);
            return "SENT";
        } catch (Exception ex) {
            repo.logEmailDelivery(toEmail, subject, templateType, "FAILED", ex.getMessage());
            log.warn("Failed to deliver email [{}] to {}: {}", templateType, toEmail, ex.getMessage());
            return "FAILED";
        }
    }

    private String buildBrandedTemplate(String heading, String greeting, String innerHtml, String ctaUrl, String ctaLabel) {
        return """
                <!DOCTYPE html>
                <html>
                <body style="margin:0;padding:0;background-color:#f1f5f9;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;">
                  <div style="max-width:600px;margin:24px auto;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e2e8f0;box-shadow:0 4px 16px rgba(15,23,42,0.06);">
                    <div style="background:linear-gradient(135deg,#14532d,#059669);padding:24px 28px;color:#ffffff;">
                      <div style="font-size:12px;letter-spacing:1.2px;text-transform:uppercase;opacity:0.85;font-weight:700;">RecycleConnect Ethiopia</div>
                      <h1 style="margin:6px 0 0;font-size:20px;line-height:1.3;">""" + escape(heading) + """
                      </h1>
                    </div>
                    <div style="padding:28px;color:#334155;font-size:14px;line-height:1.6;">
                      <p style="margin-top:0;font-weight:600;color:#0f172a;">""" + greeting + """
                      </p>
                      """ + innerHtml + """
                      <div style="margin-top:24px;">
                        <a href=\"""" + escape(ctaUrl) + """
                        \" style="display:inline-block;background:#15803d;color:#ffffff;text-decoration:none;font-weight:600;padding:12px 22px;border-radius:10px;font-size:14px;">""" + escape(ctaLabel) + """
                        </a>
                      </div>
                    </div>
                    <div style="background:#f8fafc;padding:16px 28px;border-top:1px solid #e2e8f0;font-size:12px;color:#64748b;">
                      Sent by RecycleConnect Circular Economy Marketplace &bull; Addis Ababa, Ethiopia
                    </div>
                  </div>
                </body>
                </html>
                """;
    }

    private String escape(String text) {
        if (text == null) return "";
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
