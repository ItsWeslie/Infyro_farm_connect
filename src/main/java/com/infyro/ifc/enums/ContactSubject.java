package com.infyro.ifc.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Supported contact subjects. JSON labels match the current landing-page form.
 */
public enum ContactSubject {

    GENERAL_ENQUIRY("General enquiry"),
    PRODUCT_SUPPORT("Product support"),
    FEEDBACK_OR_SUGGESTION("Feedback or suggestion"),
    PARTNERSHIP_OR_COLLABORATION("Partnership or collaboration"),
    OTHER("Other");

    private final String label;

    ContactSubject(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ContactSubject fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (ContactSubject subject : values()) {
            if (subject.label.equals(label)) {
                return subject;
            }
        }
        throw new IllegalArgumentException("Unsupported contact subject");
    }
}
