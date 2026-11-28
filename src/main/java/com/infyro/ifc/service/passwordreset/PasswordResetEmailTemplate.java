
package com.infyro.ifc.service.passwordreset;

import com.infyro.ifc.dto.email.EmailMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.net.URI;

@Component
public class PasswordResetEmailTemplate {

    private static final String SUBJECT =
            "Reset your Infyro Farms password";

    private static final String TEMPLATE_PATH =
            "templates/email/password-reset-otp.html";

    private final String htmlTemplate;
    private final String logoUrl;

    public PasswordResetEmailTemplate(
            @Value("${app.email.logo-url:}") String logoUrl
    ) {
        this.logoUrl = logoUrl;
        this.htmlTemplate = loadTemplate();
    }

    public EmailMessage build(PasswordResetEmailEvent event) {

        String validity = formatValidity(event.validitySeconds());

        return new EmailMessage(
                event.email(),
                SUBJECT,
                buildTextContent(event, validity),
                buildHtmlContent(event, validity),
                null
        );
    }

    private String loadTemplate() {

        ClassPathResource resource =
                new ClassPathResource(TEMPLATE_PATH);

        try (InputStream inputStream = resource.getInputStream()) {

            return new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Failed to load password reset email template",
                    e
            );
        }
    }

    private String buildHtmlContent(
            PasswordResetEmailEvent event,
            String validity
    ) {

        return htmlTemplate
                .replace("{{BRAND_LOGO}}", buildLogo())
                .replace("{{SHIELD_CHECK_ICON}}",
                        buildIcon("shield-check.png", 30))
                .replace("{{CLOCK_ICON}}",
                        buildIcon("clock.png", 14))
                .replace("{{SHIELD_ALERT_ICON}}",
                        buildIcon("shield-alert.png", 22))
                .replace("{{OTP_DIGITS}}",
                        buildOtpDigits(event.otp()))
                .replace("{{OTP_VALIDITY}}", validity)
                .replace("{{YEAR}}",
                        String.valueOf(Year.now().getValue()));
    }

    private String buildOtpDigits(String otp) {

        if (otp == null || !otp.matches("[0-9]+")) {
            throw new IllegalArgumentException(
                    "Invalid verification code format"
            );
        }

        StringBuilder digits = new StringBuilder();

        for (char digit : otp.toCharArray()) {

            digits.append("""
                <span style="
                    display:inline-block;
                    vertical-align:middle;
                    width:30px;
                    height:46px;
                    line-height:46px;
                    margin:0 2px;
                    background-color:#FFFFFF;
                    border:1px solid #D0DDBD;
                    border-radius:8px;
                    font-family:'Manrope','Segoe UI',Arial,sans-serif;
                    font-size:25px;
                    font-weight:800;
                    color:#224823;
                    text-align:center;
                ">%s</span>""".formatted(digit));
        }

        return digits.toString();
    }

    private String buildLogo() {

        if (logoUrl == null
                || logoUrl.isBlank()
                || !logoUrl.startsWith("https://")) {
            return "";
        }

        return """
            <img src="%s"
                 alt=""
                 width="46"
                 height="46"
                 style="
                     display:block;
                     width:46px;
                     height:46px;
                     background-color:#FFFFFF;
                     border:1px solid #224823;
                     border-radius:50%%;
                 ">
            """.formatted(HtmlUtils.htmlEscape(logoUrl));
    }

    private String formatValidity(long seconds) {

        if (seconds >= 60 && seconds % 60 == 0) {

            long minutes = seconds / 60;

            return minutes + (minutes == 1
                    ? " minute"
                    : " minutes");
        }

        return seconds + (seconds == 1
                ? " second"
                : " seconds");
    }

    private String buildIcon(String filename, int size) {

        if (logoUrl == null
                || logoUrl.isBlank()
                || !logoUrl.startsWith("https://")) {
            return "";
        }

        String iconUrl = URI.create(logoUrl)
                .resolve(filename)
                .toString();

        return """
            <img src="%s"
                 alt=""
                 width="%d"
                 height="%d"
                 style="
                     display:block;
                     border:0;
                 ">
            """.formatted(
                HtmlUtils.htmlEscape(iconUrl),
                size,
                size
        );
    }

    private String buildTextContent(
            PasswordResetEmailEvent event,
            String validity
    ) {

        return """
                INFYRO FARMS

                Reset your password

                Hi,

                We received a request to reset the password
                associated with your Infyro Farms account.

                Enter the verification code below to continue
                resetting your password.

                YOUR VERIFICATION CODE

                %s

                This code is valid for %s from your request.

                YOUR SECURITY MATTERS

                Never share this code with anyone. The Infyro team
                will never ask for your verification code or password.

                Didn't request a password reset?

                You can safely ignore this email. Your password
                will remain unchanged unless a password reset
                is completed.

                Best regards,
                The Infyro Farms Team

                ----------------------------------------

                Infyro Farms - A product of Infyro Inc.

                Copyright %d Infyro Farms.
                All rights reserved.

                This is an automated email. Please do not reply.
                """.formatted(
                event.otp(),
                validity,
                Year.now().getValue()
        );
    }
}
