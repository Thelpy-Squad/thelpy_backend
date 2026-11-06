package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.*;
import thelpy.thelpy_backend.dto.helpline.HelplineDto;
import thelpy.thelpy_backend.entity.Helpline;
import thelpy.thelpy_backend.exception.AuthenticationFailedException;
import thelpy.thelpy_backend.exception.DuplicateResourceException;
import thelpy.thelpy_backend.repository.HelplineRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TherapistAndHelplineServiceTest {

    @Autowired
    private TherapistService therapistService;

    @Autowired
    private HelplineService helplineService;

    @Autowired
    private HelplineRepository helplineRepository;

    @Test
    void shouldRegisterAndAuthenticateTherapist() {
        TherapistProfileDto registered = therapistService.register(
                "terapeuta.test@example.com",
                "TajneHaslo123!",
                "Jan",
                "Kowalski",
                "mgr"
        );
        assertNotNull(registered.getId());
        assertEquals("mgr Jan Kowalski", registered.getDisplayName());

        // Attempting to register again with same email throws DuplicateResourceException
        assertThrows(DuplicateResourceException.class, () -> therapistService.register(
                "terapeuta.test@example.com",
                "InneHaslo!",
                "Jan",
                "Kowalski",
                null
        ));

        // Authenticate with valid password
        TherapistProfileDto authenticated = therapistService.authenticate(LoginRequestDto.builder()
                .email("terapeuta.test@example.com")
                .password("TajneHaslo123!")
                .build());
        assertEquals(registered.getId(), authenticated.getId());

        // Authenticate with invalid password
        assertThrows(AuthenticationFailedException.class, () -> therapistService.authenticate(LoginRequestDto.builder()
                .email("terapeuta.test@example.com")
                .password("ZleHaslo")
                .build()));

        // Update profile
        TherapistProfileDto updated = therapistService.updateProfile(registered.getId(), UpdateTherapistProfileDto.builder()
                .name("Jan")
                .surname("Kowalski-Nowak")
                .title("dr")
                .build());
        assertEquals("dr Jan Kowalski-Nowak", updated.getDisplayName());
    }

    @Test
    void shouldAuthenticateWithGoogleOAuth() {
        GoogleAuthRequestDto googleDto = GoogleAuthRequestDto.builder()
                .googleId("google-sub-12345")
                .email("google.user@example.com")
                .name("Adam")
                .surname("Mickiewicz")
                .build();

        TherapistProfileDto profile = therapistService.authenticateGoogle(googleDto);
        assertNotNull(profile.getId());
        assertEquals("Adam Mickiewicz", profile.getDisplayName());

        // Re-authenticating with same Google ID returns existing therapist
        TherapistProfileDto profile2 = therapistService.authenticateGoogle(googleDto);
        assertEquals(profile.getId(), profile2.getId());
    }

    @Test
    void shouldRetrieveHelplinesSorted() {
        helplineRepository.save(Helpline.builder().name("Telefon Zaufania 1").number("116 123").sortOrder(2).build());
        helplineRepository.save(Helpline.builder().name("Centrum Wsparcia").number("800 70 22 22").sortOrder(1).build());

        List<HelplineDto> helplines = helplineService.getHelplines();
        assertFalse(helplines.isEmpty());
        assertTrue(helplines.get(0).getSortOrder() <= helplines.get(1).getSortOrder());
    }
}
