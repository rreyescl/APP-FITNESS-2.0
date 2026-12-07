package com.appfitness.mail;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * Envío asíncrono después de confirmar la transacción: no revela por el tiempo si la cuenta existe y un fallo
 * del correo no rompe el flujo principal (CA-22). Las plantillas escapan el contenido de usuario (Thymeleaf).
 */
@Component
class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final SpringTemplateEngine templates;
    private final MailGateway gateway;

    MailService(SpringTemplateEngine templates, MailGateway gateway) {
        this.templates = templates;
        this.gateway = gateway;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(MailRequested e) {
        try {
            Context ctx = new Context(Locale.forLanguageTag("es"));
            ctx.setVariable("displayName", e.displayName());
            ctx.setVariable("link", e.link());
            ctx.setVariable("actorName", e.actorName());
            String template;
            String subject;
            String text;
            switch (e.kind()) {
                case EMAIL_VERIFICATION -> {
                    template = "mail/email-verification";
                    subject = "Confirma tu correo en App Fitness";
                    text = "Hola, " + e.displayName() + ".\n\nConfirma tu correo con este enlace (vence en 24 horas). Te pediremos "
                            + "la contraseña que elegiste al registrarte:\n" + e.link()
                            + "\n\nSi no creaste esta cuenta, no la confirmes: ignora este mensaje.";
                }
                case EMAIL_VERIFICATION_RESUMED -> {
                    template = "mail/email-verification-resumed";
                    subject = "Confirma tu correo y elige tu contraseña en App Fitness";
                    text = "Hola, " + e.displayName() + ".\n\nAlguien intentó registrar de nuevo este correo. Para activar la cuenta "
                            + "debes confirmar tu correo y elegir una contraseña nueva con este enlace (vence en 24 horas):\n"
                            + e.link() + "\n\nSi no fuiste tú, ignora este mensaje.";
                }
                case PASSWORD_RECOVERY -> {
                    template = "mail/password-recovery";
                    subject = "Recupera tu contraseña de App Fitness";
                    text = "Hola, " + e.displayName() + ".\n\nUsa este enlace para elegir una contraseña nueva (vence en 1 hora):\n"
                            + e.link() + "\n\nAl cambiarla se cerrarán tus sesiones abiertas. Si no lo pediste, ignora este mensaje.";
                }
                case INVITATION -> {
                    template = "mail/invitation";
                    subject = "Invitación a App Fitness";
                    text = e.actorName() + " te invita a unirte como alumno en App Fitness. Revisa la invitación y decide si aceptarla "
                            + "(vence en 14 días):\n" + e.link() + "\n\nSi no esperabas este mensaje, ignóralo.";
                }
                case LINK_ENDED -> {
                    template = "mail/link-ended";
                    subject = "Vinculación finalizada en App Fitness";
                    text = "Hola, " + e.displayName() + ".\n\nLa vinculación con " + e.actorName() + " ha finalizado.";
                }
                case ACCOUNT_ALREADY_EXISTS -> {
                    template = "mail/account-exists";
                    subject = "Intento de registro en App Fitness";
                    text = "Hola, " + e.displayName() + ".\n\nAlguien intentó registrar tu correo, que ya tiene una cuenta. "
                            + "Si fuiste tú, inicia sesión o recupera tu contraseña. Si no, ignora este mensaje.";
                }
                default -> throw new IllegalStateException();
            }
            gateway.send(new MailGateway.OutgoingMail(e.to(), subject, text, templates.process(template, ctx)));
        } catch (RuntimeException ex) {
            // No se registra el destinatario ni el enlace.
            log.warn("No se pudo enviar el correo de tipo {}", e.kind(), ex);
        }
    }
}
