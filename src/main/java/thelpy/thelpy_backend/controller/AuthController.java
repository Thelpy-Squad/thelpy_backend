package thelpy.thelpy_backend.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.auth.*;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.PairingService;
import thelpy.thelpy_backend.service.TherapistService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final TherapistService therapistService;
    private final PairingService pairingService;
    private final JwtTokenService jwtTokenService;

    // --- Web: Therapist Authentication ---

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResultDto> login(
            @Valid @RequestBody LoginRequestDto dto,
            HttpServletResponse response
    ) {
        TherapistProfileDto profile = therapistService.authenticate(dto);
        String token = jwtTokenService.generateTherapistToken(profile.getId());

        addSessionCookie(response, token);

        return ResponseEntity.ok(LoginResultDto.builder()
                .ok(true)
                .therapist(profile)
                .token(token)
                .build());
    }

    @PostMapping("/auth/google")
    public ResponseEntity<LoginResultDto> loginGoogle(
            @Valid @RequestBody GoogleAuthRequestDto dto,
            HttpServletResponse response
    ) {
        TherapistProfileDto profile = therapistService.authenticateGoogle(dto);
        String token = jwtTokenService.generateTherapistToken(profile.getId());

        addSessionCookie(response, token);

        return ResponseEntity.ok(LoginResultDto.builder()
                .ok(true)
                .therapist(profile)
                .token(token)
                .build());
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("thelpy_session", "");
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auth/me")
    public ResponseEntity<TherapistProfileDto> getMe(@AuthenticationPrincipal UserPrincipal principal) {
        TherapistProfileDto profile = therapistService.getProfile(principal.getId());
        return ResponseEntity.ok(profile);
    }

    // --- Mobile: Patient Pairing & Token Refresh ---

    @PostMapping("/patient/link")
    public ResponseEntity<LinkDeviceResponseDto> linkPatient(@Valid @RequestBody LinkDeviceRequestDto dto) {
        LinkDeviceResponseDto response = pairingService.linkDevice(dto);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/patient/token/refresh")
    public ResponseEntity<TokenResponseDto> refreshToken(@Valid @RequestBody TokenRefreshRequestDto dto) {
        TokenResponseDto response = pairingService.refreshPatientToken(dto);
        return ResponseEntity.ok(response);
    }

    private void addSessionCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("thelpy_session", token);
        cookie.setPath("/");
        cookie.setMaxAge(28800); // 8 hours
        cookie.setHttpOnly(false); // Accessible to JavaScript for Next.js auth guard
        response.addCookie(cookie);
    }
}
