package com.infyro.ifc.service.email.strategy;

import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.enums.EmailProvider;
import com.infyro.ifc.exception.EmailDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(
        name = "app.email.provider",
        havingValue = "GMAIL",
        matchIfMissing = true
)
public class GmailEmailStrategy implements EmailStrategy {
    private final JavaMailSender mailSender;
    private final String senderEmail;

    public GmailEmailStrategy(JavaMailSender mailSender,
                              @Value("${spring.mail.username}") String senderEmail
    ) {
        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
    }

    @Override
    public EmailProvider getProvider() {
        return EmailProvider.GMAIL;
    }

    @Override
    public void send(EmailMessage message) {

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();

            boolean hasHtml = message.htmlContent() != null
                    && !message.htmlContent().isBlank();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    hasHtml,
                    StandardCharsets.UTF_8.name()
            );

            helper.setValidateAddresses(true);

            helper.setFrom(senderEmail);
            helper.setTo(message.to());
            helper.setSubject(message.subject());

            if (hasHtml) {
                helper.setText(
                        message.textContent(),
                        message.htmlContent()
                );
            } else {
                helper.setText(message.textContent());
            }

            if (message.replyTo() != null
                    && !message.replyTo().isBlank()) {

                helper.setReplyTo(message.replyTo());
            }

            mailSender.send(mimeMessage);

        } catch (MessagingException | MailException e) {

            throw new EmailDeliveryException("Failed to deliver email through Gmail", e);
        }
    }
}
