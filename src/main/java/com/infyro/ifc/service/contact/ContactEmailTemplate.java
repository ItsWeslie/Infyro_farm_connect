package com.infyro.ifc.service.contact;

import com.infyro.ifc.config.ContactProperties;
import com.infyro.ifc.dto.contact.ContactRequest;
import com.infyro.ifc.dto.email.EmailMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Creates separate team and acknowledgement messages. The acknowledgement
 * intentionally does not reflect any visitor-controlled content.
 */
@Component
public class ContactEmailTemplate {

    private static final String TEMPLATE_DIRECTORY = "templates/email/";
    private final ContactProperties properties;
    private final String teamTemplate;
    private final String acknowledgementTemplate;

    public ContactEmailTemplate(ContactProperties properties) {
        this.properties = properties;
        this.teamTemplate = loadTemplate("contact-team.html");
        this.acknowledgementTemplate = loadTemplate("contact-acknowledgement.html");
    }

    public EmailMessage buildTeamMessage(ContactRequest request) {
        String subject = request.subject().getLabel();
        String name = request.name().strip();
        String message = request.message().strip();
        String text = """
                New enquiry from the Infyro Farms contact form

                Name: %s
                Email: %s
                Subject: %s

                Message:
                %s

                Reply to this email to contact the visitor.
                """.formatted(name, request.email(), subject, message);

        String html = teamTemplate.formatted(
                escape(name), escape(request.email()), escape(subject),
                escape(message).replace("\r\n", "\n").replace('\r', '\n')
                        .replace("\n", "<br>"));

        return new EmailMessage(
                properties.getTeamEmail(),
                "Infyro Farms | New enquiry: " + subject,
                text,
                html,
                request.email()
        );
    }

    public EmailMessage buildAcknowledgement(ContactRequest request) {
        String text = """
                Thank you for contacting Infyro Farms.

                We have received your message. Our team will review your
                enquiry and get back to you as soon as possible.

                If you did not submit a contact enquiry, you can ignore
                this email. Please do not send passwords or verification codes.

                Best regards,
                The Infyro Farms Team

                Infyro Farms - A product of Infyro Inc.
                """;

        return new EmailMessage(
                request.email(),
                "Thank you for contacting Infyro Farms",
                text,
                acknowledgementTemplate,
                properties.getTeamEmail()
        );
    }

    private String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }

    private String loadTemplate(String fileName) {
        ClassPathResource resource = new ClassPathResource(TEMPLATE_DIRECTORY + fileName);
        try (InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load contact email template", exception);
        }
    }
}
