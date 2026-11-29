package com.infyro.ifc.service.contact;

import com.infyro.ifc.dto.api.ApiResponse;
import com.infyro.ifc.dto.contact.ContactRequest;
import com.infyro.ifc.enums.RateLimitPolicy;
import com.infyro.ifc.security.RateLimitService;
import com.infyro.ifc.service.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Email-only contact workflow. The team notification is authoritative for
 * submission success. Acknowledgement delivery is best effort.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContactService {

    private static final String GLOBAL_SUBJECT = "contact";

    private final RateLimitService rateLimits;
    private final ContactEmailTemplate templates;
    private final EmailService emailService;

    public ApiResponse submit(ContactRequest request, String remoteAddress) {
        rateLimits.check(RateLimitPolicy.CONTACT_IP, remoteAddress);
        rateLimits.check(RateLimitPolicy.CONTACT_EMAIL,
                request.email().toLowerCase(Locale.ROOT));
        rateLimits.check(RateLimitPolicy.CONTACT_GLOBAL, GLOBAL_SUBJECT);

        // If the provider rejects the team email, propagate the failure and
        // do not send a misleading acknowledgement.
        emailService.sendEmail(templates.buildTeamMessage(request));

        try {
            emailService.sendEmail(templates.buildAcknowledgement(request));
        } catch (RuntimeException exception) {
            // Do not prompt a duplicate submission after team acceptance.
            // Avoid logging visitor addresses, message bodies or SMTP details.
            log.warn("Contact acknowledgement could not be sent");
        }

        return new ApiResponse(
                "Your message has been submitted. Thank you for contacting the Infyro team.");
    }
}
