package com.infyro.ifc.service.passwordreset;

import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.service.email.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;

@Component
@Slf4j
public class PasswordResetEmailListener {

    private final EmailService emailService;
    private final ThreadPoolTaskExecutor emailExecutor;
    private final PasswordResetEmailTemplate emailTemplate;

    public PasswordResetEmailListener(
            EmailService emailService,
            @Qualifier("emailExecutor")
            ThreadPoolTaskExecutor emailExecutor,
            PasswordResetEmailTemplate emailTemplate
    ) {
        this.emailService = emailService;
        this.emailExecutor = emailExecutor;
        this.emailTemplate = emailTemplate;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(PasswordResetEmailEvent event) {

        try {

            emailExecutor.execute(() -> sendOtpEmail(event));

        } catch (TaskRejectedException e) {

            log.warn("Password recovery email queue is full");
        }
    }

    private void sendOtpEmail(PasswordResetEmailEvent event) {

        if (!event.expiresAt().isAfter(Instant.now())) {
            return;
        }

        try {

            EmailMessage message = emailTemplate.build(event);

            emailService.sendEmail(message);

        } catch (RuntimeException e) {

            log.warn("Password recovery email delivery failed");
        }
    }
}
