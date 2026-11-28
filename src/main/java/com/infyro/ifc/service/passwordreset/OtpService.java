package com.infyro.ifc.service.passwordreset;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String HASH_ALGORITHM = "SHA-256";

    private final SecretKeySpec otpKey;

    public OtpService(@Value("${auth.password-reset.otp-secret}") String otpSecret) {
        byte[] key = Base64.getDecoder().decode(otpSecret);

        if (key.length < 32) {
            throw new IllegalArgumentException(
                    "OTP secret must contain at least 32 bytes"
            );
        }

        this.otpKey = new SecretKeySpec(key, HMAC_ALGORITHM);
    }

    public String generateOtp() {
        return String.format(
                Locale.ROOT,
                "%06d",
                RANDOM.nextInt(1_000_000)
        );
    }

    public String hashOtp(Long userId, String otp) {

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(otpKey);

            String input = "password-reset:" + userId + ":" + otp;

            byte[] hash = mac.doFinal(
                    input.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        }
        catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to hash OTP", e);
        }
    }

    public boolean verifyOtp(Long userId, String otp, String storedHash) {

        if (userId == null || otp == null || storedHash == null
                || !otp.matches("[0-9]{6}")
                || !storedHash.matches("[a-fA-F0-9]{64}"))
        {
            return false;
        }

        byte[] actual = HexFormat.of()
                .parseHex(hashOtp(userId, otp));

        byte[] expected = HexFormat.of()
                .parseHex(storedHash);

        return MessageDigest.isEqual(actual, expected);
    }

    public String generateResetToken() {

        byte[] bytes = new byte[32];

        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public String hashResetToken(String resetToken) {

        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);

            byte[] hash = digest.digest(resetToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to hash reset token", e);
        }
    }
}
