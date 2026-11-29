package com.infyro.ifc.service.contact;

import com.infyro.ifc.config.ContactProperties;
import com.infyro.ifc.dto.contact.ContactRequest;
import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.enums.ContactSubject;
import com.infyro.ifc.enums.RateLimitPolicy;
import com.infyro.ifc.exception.EmailDeliveryException;
import com.infyro.ifc.security.RateLimitService;
import com.infyro.ifc.service.email.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContactServiceTest {

    private final ContactRequest request = new ContactRequest(
            "Visitor <name>", "Visitor@example.com", ContactSubject.PRODUCT_SUPPORT,
            "<script>alert(1)</script>\nQuestion about crops.");
    private final RateLimitService limits = mock(RateLimitService.class);
    private final EmailService emails = mock(EmailService.class);
    private final ContactProperties properties = new ContactProperties();
    private final ContactEmailTemplate templates = new ContactEmailTemplate(properties, "https://example.invalid/email-assets/brand-logo.png");
    private final ContactService service = new ContactService(limits, templates, emails);
    private final String ip = "192.0.2.10";

    @Test
    void appliesAllLimitsBeforeSendingTeamEmailThenAcknowledgement() {
        var result = service.submit(request, ip);
        assertNotNull(result.getMessage());

        ArgumentCaptor<EmailMessage> messages = ArgumentCaptor.forClass(EmailMessage.class);
        var order = inOrder(limits, emails);
        order.verify(limits).check(RateLimitPolicy.CONTACT_IP, ip);
        order.verify(limits).check(RateLimitPolicy.CONTACT_EMAIL, "visitor@example.com");
        order.verify(limits).check(RateLimitPolicy.CONTACT_GLOBAL, "contact");
        order.verify(emails, times(2)).sendEmail(messages.capture());

        EmailMessage team = messages.getAllValues().getFirst();
        EmailMessage acknowledgement = messages.getAllValues().getLast();
        assertEquals(properties.getTeamEmail(), team.to());
        assertEquals(request.email(), team.replyTo());
        assertEquals(request.email(), acknowledgement.to());
        assertEquals(properties.getTeamEmail(), acknowledgement.replyTo());
        assertTrue(team.htmlContent().contains("&lt;script&gt;"));
        assertFalse(team.htmlContent().contains("<script>"));
        assertTrue(team.htmlContent().contains("<br>"));
        assertTrue(team.textContent().contains(request.message()));
        assertFalse(acknowledgement.htmlContent().contains(request.message()));
        assertFalse(acknowledgement.htmlContent().contains(request.name()));
        assertFalse(acknowledgement.textContent().contains(request.name()));
    }

    @Test
    void blockedSubmissionSendsNeitherEmail() {
        doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS))
                .when(limits).check(RateLimitPolicy.CONTACT_GLOBAL, "contact");

        assertThrows(ResponseStatusException.class, () -> service.submit(request, ip));
        verifyNoInteractions(emails);
    }

    @Test
    void failedTeamDeliveryPreventsAcknowledgement() {
        doThrow(new EmailDeliveryException("Mail unavailable", new IllegalStateException()))
                .when(emails).sendEmail(any());

        assertThrows(EmailDeliveryException.class, () -> service.submit(request, ip));
        verify(emails, times(1)).sendEmail(any());
    }

    @Test
    void acknowledgementFailureDoesNotTurnAcceptedEnquiryIntoFailure() {
        doNothing().doThrow(new EmailDeliveryException("Mail unavailable", new IllegalStateException()))
                .when(emails).sendEmail(any());

        assertNotNull(service.submit(request, ip).getMessage());
        verify(emails, times(2)).sendEmail(any());
    }

    @Test
    void bothEmailsReuseConfiguredBrandLogoAndFooter() {
        for (EmailMessage email : java.util.List.of(
                templates.buildTeamMessage(request), templates.buildAcknowledgement(request))) {
            assertTrue(email.htmlContent().contains("https://example.invalid/email-assets/brand-logo.png"));
            assertTrue(email.htmlContent().contains("width=\"100%\""));
            assertTrue(email.htmlContent().contains(String.valueOf(java.time.Year.now().getValue())));
            assertTrue(email.htmlContent().contains("A product of Infyro Inc."));
            assertFalse(email.htmlContent().contains("width=\"100%%\""));
        }
    }

    @Test
    void logoIsOptionalAndUnsafeSchemeIsIgnored() {
        for (String url : java.util.List.of("", "http://example.invalid/logo.png", "javascript:alert(1)")) {
            var unbranded = new ContactEmailTemplate(properties, url);
            assertFalse(unbranded.buildTeamMessage(request).htmlContent().contains("<img"));
            assertFalse(unbranded.buildAcknowledgement(request).htmlContent().contains("<img"));
            assertTrue(unbranded.buildAcknowledgement(request).htmlContent().contains("Infyro</span>"));
        }
    }

    @Test
    void teamRecipientCanBeConfigured() {
        properties.setTeamEmail("support@example.com");
        assertEquals("support@example.com", templates.buildTeamMessage(request).to());
        assertEquals("support@example.com", templates.buildAcknowledgement(request).replyTo());
    }
}
