package com.appfitness.mail;

/** Puerto de salida del correo. En local lo implementa SMTP hacia Mailpit (ADR-T08). */
public interface MailGateway {
    void send(OutgoingMail mail);

    record OutgoingMail(String to, String subject, String text, String html) {}
}
