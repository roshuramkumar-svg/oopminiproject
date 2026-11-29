package com.lumen.auth;

public interface EmailSender {
    boolean isConfigured();

    void send(String recipient, String subject, String body) throws EmailDeliveryException;
}
