package com.infyro.ifc.dto;

import com.infyro.ifc.dto.contact.ContactRequest;
import com.infyro.ifc.enums.ContactSubject;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ContactRequestTest {

    @Test
    void acceptsValidContactRequest() {
        ContactRequest request = new ContactRequest("Test user",
                "visitor@example.com", ContactSubject.PRODUCT_SUPPORT,
                "I have a question about crop management.");
        assertTrue(invalidFields(request).isEmpty());
    }

    @Test
    void rejectsBlankAndMissingFields() {
        assertEquals(Set.of("name", "email", "subject", "message"),
                invalidFields(new ContactRequest(" ", "", null, " ")));
    }

    @Test
    void rejectsInvalidEmailAndOversizedText() {
        assertEquals(Set.of("name", "email", "message"),
                invalidFields(new ContactRequest("a".repeat(101),
                        "visitor@example.com\r\nBcc: other@example.com",
                        ContactSubject.OTHER, "a".repeat(2001))));
    }

    @Test
    void acceptsExistingFrontendSubjectLabels() throws Exception {
        var mapper = JsonMapper.builder().build();
        for (ContactSubject subject : ContactSubject.values()) {
            String json = mapper.writeValueAsString(subject);
            assertEquals(subject, mapper.readValue(json, ContactSubject.class));
            assertEquals(subject, ContactSubject.fromLabel(subject.getLabel()));
        }
        assertThrows(IllegalArgumentException.class,
                () -> ContactSubject.fromLabel("Unsupported subject"));
        assertThrows(Exception.class,
                () -> mapper.readValue("\"Unsupported subject\"", ContactSubject.class));
    }

    @Test
    void diagnosticsDoNotExposeContactData() {
        var request = new ContactRequest("Private Name", "private@example.com",
                ContactSubject.OTHER, "Private message");
        assertEquals("ContactRequest[REDACTED]", request.toString());
    }

    private Set<String> invalidFields(ContactRequest request) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(request).stream()
                    .map(violation -> violation.getPropertyPath().toString())
                    .collect(Collectors.toSet());
        }
    }
}
