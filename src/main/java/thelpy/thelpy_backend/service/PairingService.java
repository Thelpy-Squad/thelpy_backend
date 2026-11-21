package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.LinkDeviceRequestDto;
import thelpy.thelpy_backend.dto.auth.LinkDeviceResponseDto;
import thelpy.thelpy_backend.dto.auth.TokenRefreshRequestDto;
import thelpy.thelpy_backend.dto.auth.TokenResponseDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.entity.PairingCode;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.PatientRefreshToken;
import thelpy.thelpy_backend.entity.enums.PatientStatus;
import thelpy.thelpy_backend.exception.InvalidPairingCodeException;
import thelpy.thelpy_backend.exception.InvalidTokenException;
import thelpy.thelpy_backend.exception.PairingCodeExpiredException;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.repository.PairingCodeRepository;
import thelpy.thelpy_backend.repository.PatientRefreshTokenRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.service.helper.JwtTokenService;
import thelpy.thelpy_backend.service.helper.PairingCodeGenerator;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PairingService {

    private static final Duration PAIRING_CODE_VALIDITY = Duration.ofHours(24);
    private static final Duration REFRESH_TOKEN_VALIDITY = Duration.ofDays(30);

    private final PairingCodeRepository pairingCodeRepository;
    private final PatientRepository patientRepository;
    private final PatientRefreshTokenRepository patientRefreshTokenRepository;
    private final PairingCodeGenerator pairingCodeGenerator;
    private final JwtTokenService jwtTokenService;

    public PatientDraftDto regenerateCode(UUID patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId));

        String newCode = pairingCodeGenerator.generateCode();
        Instant expiresAt = Instant.now().plus(PAIRING_CODE_VALIDITY);

        PairingCode pairingCode = PairingCode.builder()
                .patientId(patientId)
                .code(newCode)
                .expiresAt(expiresAt)
                .build();

        pairingCodeRepository.save(pairingCode);

        return PatientDraftDto.builder()
                .patientId(patientId)
                .alias(patient.getAlias())
                .pairingCode(newCode)
                .pairingCodeExpiresAt(expiresAt)
                .build();
    }

    public LinkDeviceResponseDto linkDevice(LinkDeviceRequestDto dto) {
        String sanitizedCode = pairingCodeGenerator.sanitizeCode(dto.getCode());

        PairingCode pairingCode = pairingCodeRepository.findByCode(sanitizedCode)
                .orElseThrow(() -> new InvalidPairingCodeException("Link code not recognised."));

        if (pairingCode.getUsedAt() != null) {
            throw new InvalidPairingCodeException("Link code has already been used.");
        }

        if (pairingCode.getExpiresAt().isBefore(Instant.now())) {
            throw new PairingCodeExpiredException("Link code has expired.");
        }

        Patient patient = patientRepository.findById(pairingCode.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + pairingCode.getPatientId()));

        // Mark code as used
        pairingCode.setUsedAt(Instant.now());
        pairingCodeRepository.save(pairingCode);

        // Activate patient app link
        patient.setStatus(PatientStatus.ACTIVE);
        patient.setDraft(false);
        patient.setAppLinkedAt(Instant.now());
        patientRepository.save(patient);

        // Issue tokens
        String accessToken = jwtTokenService.generateAccessToken(patient.getId());
        String refreshToken = jwtTokenService.generateRefreshToken();
        String tokenHash = jwtTokenService.hashToken(refreshToken);

        PatientRefreshToken refreshTokenEntity = PatientRefreshToken.builder()
                .patientId(patient.getId())
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_VALIDITY))
                .build();

        patientRefreshTokenRepository.save(refreshTokenEntity);

        return LinkDeviceResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtTokenService.getAccessTokenLifetimeSeconds())
                .patientId(patient.getId())
                .alias(patient.getAlias())
                .build();
    }

    public TokenResponseDto refreshPatientToken(TokenRefreshRequestDto dto) {
        String tokenHash = jwtTokenService.hashToken(dto.getRefreshToken());

        PatientRefreshToken currentToken = patientRefreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token."));

        if (currentToken.getRevokedAt() != null) {
            throw new InvalidTokenException("Refresh token has been revoked.");
        }

        if (currentToken.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidTokenException("Refresh token has expired.");
        }

        Patient patient = patientRepository.findById(currentToken.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + currentToken.getPatientId()));

        // Revoke current token
        currentToken.setRevokedAt(Instant.now());
        patientRefreshTokenRepository.save(currentToken);

        // Rotate and issue new token pair
        String newAccessToken = jwtTokenService.generateAccessToken(patient.getId());
        String newRefreshToken = jwtTokenService.generateRefreshToken();
        String newTokenHash = jwtTokenService.hashToken(newRefreshToken);

        PatientRefreshToken nextToken = PatientRefreshToken.builder()
                .patientId(patient.getId())
                .tokenHash(newTokenHash)
                .expiresAt(Instant.now().plus(REFRESH_TOKEN_VALIDITY))
                .build();

        patientRefreshTokenRepository.save(nextToken);

        return TokenResponseDto.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(jwtTokenService.getAccessTokenLifetimeSeconds())
                .patientId(patient.getId())
                .alias(patient.getAlias())
                .build();
    }
}
