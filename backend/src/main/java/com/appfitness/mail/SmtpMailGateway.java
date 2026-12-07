package com.appfitness.mail;

import com.appfitness.common.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
class SmtpMailGateway implements MailGateway {
    private final JavaMailSender sender;
    private final AppProperties props;

    SmtpMailGateway(JavaMailSender sender, AppProperties props) {
        this.sender = sender;
        this.props = props;
    }

    @Override
    public void send(OutgoingMail mail) {
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(props.mailFrom());
            helper.setTo(mail.to());
            helper.setSubject(mail.subject());
            helper.setText(mail.text(), mail.html());
            sender.send(message);
        } catch (jakarta.mail.MessagingException e) {
            throw new IllegalStateException("mail_send_failed", e);
        }
    }
}
