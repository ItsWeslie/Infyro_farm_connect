package com.infyro.ifc.dto.email;

public record EmailMessage(
        String to,
        String subject,
        String textContent,
        String htmlContent,
        String replyTo
) {
        @Override
        public String toString() {
        return "EmailMessage[REDACTED]";
        }
}
