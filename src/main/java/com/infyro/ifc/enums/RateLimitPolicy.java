package com.infyro.ifc.enums;

/**
 * Stable identifiers for independent rate-limiting policies.
 */
public enum RateLimitPolicy {
    LOGIN,
    SIGNUP,
    REFRESH,
    FORGOT_PASSWORD_IP,
    FORGOT_PASSWORD_EMAIL,
    VERIFY_OTP_IP,
    VERIFY_OTP_EMAIL,
    RESET_PASSWORD_IP,
    RESET_PASSWORD_TOKEN,
    CONTACT_IP,
    CONTACT_EMAIL,
    CONTACT_GLOBAL
}
