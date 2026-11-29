package com.lumen.auth;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public final class SmtpEmailSender implements EmailSender {
    private final String host = setting("LUMEN_SMTP_HOST");
    private final String port = settingOr("LUMEN_SMTP_PORT", "587");
    private final String username = setting("LUMEN_SMTP_USER");
    private final String password = setting("LUMEN_SMTP_PASSWORD");
    private final String from = setting("LUMEN_SMTP_FROM");

    @Override
    public boolean isConfigured() {
        return !host.isBlank() && !port.isBlank() && !username.isBlank()
                && !password.isBlank() && !from.isBlank();
    }

    @Override
    public void send(String recipient, String subject, String body) {
        if (!isConfigured()) {
            throw new EmailDeliveryException("Email delivery is not configured. Set the LUMEN_SMTP_* environment variables and restart Lumen.");
        }
        Properties properties = new Properties();
        properties.put("mail.smtp.host", host);
        properties.put("mail.smtp.port", port);
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");
        Session session = Session.getInstance(properties);
        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient));
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message, username, password);
        } catch (MessagingException e) {
            throw new EmailDeliveryException("Email could not be sent. Check the SMTP settings and try again.", e);
        }
    }

    private static String setting(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    private static String settingOr(String name, String fallback) {
        String value = setting(name);
        return value.isBlank() ? fallback : value;
    }
}
