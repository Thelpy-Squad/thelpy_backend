package thelpy.thelpy_backend.service.helper;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class PairingCodeGenerator {

    // SafeBase32 excluding 0, O, 1, I to avoid transcription errors
    private static final String SAFE_CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 6;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            int randomIndex = secureRandom.nextInt(SAFE_CHARACTERS.length());
            sb.append(SAFE_CHARACTERS.charAt(randomIndex));
        }
        return sb.toString();
    }

    public String sanitizeCode(String code) {
        if (code == null) return null;
        return code.replaceAll("[\\s-]", "").toUpperCase();
    }
}
