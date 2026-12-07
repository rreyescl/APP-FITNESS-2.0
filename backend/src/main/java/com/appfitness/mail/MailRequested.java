package com.appfitness.mail;

/** Evento de aplicación: se publica dentro de la transacción y se envía después de confirmarla. */
public record MailRequested(Kind kind, String to, String displayName, String link, String actorName) {
    public MailRequested(Kind kind, String to, String displayName, String link) {
        this(kind, to, displayName, link, null);
    }

    public enum Kind { EMAIL_VERIFICATION, EMAIL_VERIFICATION_RESUMED, PASSWORD_RECOVERY, ACCOUNT_ALREADY_EXISTS, INVITATION, LINK_ENDED }
}
