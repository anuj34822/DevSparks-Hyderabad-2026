package com.bank.util;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.util.Date;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple email notification service using JavaMail (Issue #7).
 *
 * Required system properties (all optional — service is a no-op when absent):
 *   mail.smtp.host     — SMTP server hostname (e.g. smtp.gmail.com)
 *   mail.smtp.port     — SMTP port (default 587)
 *   mail.smtp.user     — SMTP authentication username / sender address
 *   mail.smtp.password — SMTP authentication password
 *
 * Example JVM flags:
 *   -Dmail.smtp.host=smtp.example.com -Dmail.smtp.port=587
 *   -Dmail.smtp.user=notify@example.com -Dmail.smtp.password=secret
 */
public class EmailService {

    private static final Logger LOG = Logger.getLogger(EmailService.class.getName());

    private static final String SMTP_HOST = System.getProperty("mail.smtp.host");
    private static final String SMTP_PORT = System.getProperty("mail.smtp.port", "587");
    private static final String SMTP_USER = System.getProperty("mail.smtp.user");
    private static final String SMTP_PASS = System.getProperty("mail.smtp.password");

    /** Returns true when SMTP is configured. */
    private static boolean isConfigured() {
        return SMTP_HOST != null && !SMTP_HOST.isEmpty()
                && SMTP_USER != null && !SMTP_USER.isEmpty();
    }

    /**
     * Sends a transfer-confirmation email to {@code toEmail}.
     * Executed fire-and-forget in the caller's thread; wrap in a new Thread if
     * the calling code runs on an HTTP worker.
     */
    public static void sendTransferConfirmation(final String toEmail,
                                                final BigDecimal amount,
                                                final String toAccountNumber) {
        if (!isConfigured()) {
            LOG.info("SMTP not configured — skipping transfer confirmation email to " + toEmail);
            return;
        }
        if (toEmail == null || toEmail.trim().isEmpty()) {
            LOG.fine("No email address for recipient — skipping confirmation email.");
            return;
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", SMTP_HOST);
        props.put("mail.smtp.port", SMTP_PORT);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(SMTP_USER, SMTP_PASS);
            }
        });

        try {
            Message msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(SMTP_USER));
            msg.setRecipient(Message.RecipientType.TO, new InternetAddress(toEmail));
            msg.setSubject("ABC Bank - Fund Transfer Confirmation");
            msg.setSentDate(new Date());
            msg.setContent(buildHtmlBody(amount, toAccountNumber), "text/html; charset=UTF-8");
            Transport.send(msg);
            LOG.info("Transfer confirmation email sent to " + toEmail);
        } catch (MessagingException e) {
            LOG.log(Level.WARNING, "Failed to send transfer confirmation email to " + toEmail, e);
        }
    }

    private static String buildHtmlBody(BigDecimal amount, String toAccountNumber) {
        return "<html><body>" +
               "<h2>Fund Transfer Confirmation</h2>" +
               "<p>Your fund transfer has been processed successfully.</p>" +
               "<table border='1' cellpadding='6' cellspacing='0'>" +
               "<tr><th>Amount</th><td>" + amount + "</td></tr>" +
               "<tr><th>To Account</th><td>" + toAccountNumber + "</td></tr>" +
               "<tr><th>Time</th><td>" + new Date() + "</td></tr>" +
               "</table>" +
               "<p>If you did not authorise this transaction, please contact us immediately.</p>" +
               "</body></html>";
    }
}
