package thelpy.thelpy_backend.service.helper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import thelpy.thelpy_backend.exception.InvalidTokenException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class JwtTokenService {

    private final SecretKey secretKey;
    private final int accessTokenLifetimeSeconds;
    private final SecureRandom secureRandom = new SecureRandom();

    public JwtTokenService(
            @Value("${jwt.secret:thelpy-super-secure-secret-key-with-at-least-256-bits-length-for-hmac-sha-256}") String secret,
            @Value("${jwt.access-token-expiration-seconds:900}") int accessTokenLifetimeSeconds
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenLifetimeSeconds = accessTokenLifetimeSeconds;
    }

    public int getAccessTokenLifetimeSeconds() {
        return accessTokenLifetimeSeconds;
    }

    public String generateAccessToken(UUID patientId) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(accessTokenLifetimeSeconds);

        return Jwts.builder()
                .subject(patientId.toString())
                .claim("patientId", patientId.toString())
                .claim("role", "PATIENT")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    public String generateTherapistToken(UUID therapistId) {
        Instant now = Instant.now();
        // 8 hours for therapist web session
        Instant expiry = now.plusSeconds(28800);

        return Jwts.builder()
                .subject(therapistId.toString())
                .claim("therapistId", therapistId.toString())
                .claim("role", "THERAPIST")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    public Claims validateAndExtractClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("Invalid or expired JWT token: " + e.getMessage());
        }
    }

    public UUID extractPatientId(String token) {
        return extractSubjectId(token);
    }

    public UUID extractSubjectId(String token) {
        Claims claims = validateAndExtractClaims(token);
        return UUID.fromString(claims.getSubject());
    }

    public String extractRole(String token) {
        Claims claims = validateAndExtractClaims(token);
        return claims.get("role", String.class);
    }

    public String generateRefreshToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    public boolean matchesHash(String rawToken, String expectedHash) {
        String computedHash = hashToken(rawToken);
        return MessageDigest.isEqual(computedHash.getBytes(StandardCharsets.UTF_8), expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}
