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

    public PasswordResetEmailListener(
            EmailService emailService,
            @Qualifier("emailExecutor")
            ThreadPoolTaskExecutor emailExecutor
    ) {
        this.emailService = emailService;
        this.emailExecutor = emailExecutor;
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

        EmailMessage message = new EmailMessage(
                event.email(),
                "Infyro Farm - Password Reset",
                buildTextContent(event),
                buildHtmlContent(event),
                null
        );

        try {
            emailService.sendEmail(message);

        } catch (RuntimeException e) {
            log.warn("Password recovery email delivery failed");
        }
    }

    private String buildTextContent(
            PasswordResetEmailEvent event
    ) {

        return """
                Your Infyro Farm verification code is: %s

                This code is valid for %d seconds from your request.

                Do not share this code with anyone.

                If you did not request a password reset,
                you can safely ignore this email.

                Infyro Farm Team
                """.formatted(
                event.otp(),
                event.validitySeconds()
        );
    }

    private String buildHtmlContent(
            PasswordResetEmailEvent event
    ) {

        return """
                <html>
                <body style="font-family:Arial,sans-serif;
                             background:#f5f5ef;padding:24px;">

                    <div style="max-width:480px;margin:auto;
                                background:#ffffff;padding:32px;
                                border-radius:12px;">

                        <h2 style="color:#224823;">
                            Infyro Farm
                        </h2>

                        <hr style="border:0;
                                   border-top:1px solid #dddddd;">

                        <h3>Reset your password</h3>

                        <p>Use the verification code below
                           to reset your password.</p>

                        <div style="background:#edf3e8;
                                    color:#224823;
                                    text-align:center;
                                    font-size:32px;
                                    letter-spacing:8px;
                                    font-weight:bold;
                                    padding:20px;
                                    border-radius:8px;">
                            %s
                        </div>

                        <p>This code is valid for %d seconds
                           from your request.</p>

                        <p>Do not share this code with anyone.</p>

                        <p style="color:#777777;font-size:13px;">
                            If you did not request a password reset,
                            you can safely ignore this email.
                        </p>

                        <hr style="border:0;
                                   border-top:1px solid #dddddd;">

                        <p style="color:#224823;font-size:13px;">
                            Infyro Farm | Farm smarter. Grow better.
                        </p>

                    </div>

                </body>
                </html>
                """.formatted(
                event.otp(),
                event.validitySeconds()
        );
    }
}
