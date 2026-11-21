package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.LinkDeviceRequestDto;
import thelpy.thelpy_backend.dto.auth.LinkDeviceResponseDto;
import thelpy.thelpy_backend.dto.auth.TokenRefreshRequestDto;
import thelpy.thelpy_backend.dto.auth.TokenResponseDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.dto.patient.PatientResponseDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.PatientStatus;
import thelpy.thelpy_backend.exception.InvalidPairingCodeException;
import thelpy.thelpy_backend.exception.TherapyAlreadyEndedException;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PatientAndPairingServiceTest {

    @Autowired
    private PatientService patientService;

    @Autowired
    private PairingService pairingService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    private Therapist therapist;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("test.patient.therapist@example.com")
                .name("Ewa")
                .surname("Dąbrowska")
                .build());
    }

    @Test
    void shouldCreatePatientAndLinkMobileDeviceAndRefreshToken() {
        // 1. Therapist confirms new patient
        CreatePatientDto createDto = CreatePatientDto.builder()
                .alias("P-55")
                .therapyStartDate(LocalDate.now())
                .build();

        PatientDraftDto draft = patientService.confirmNewPatient(createDto, therapist.getId());
        assertNotNull(draft.getPatientId());
        assertNotNull(draft.getPairingCode());
        assertEquals(6, draft.getPairingCode().length());

        Patient patient = patientRepository.findById(draft.getPatientId()).orElseThrow();
        assertEquals(PatientStatus.PENDING, patient.getStatus());

        // 2. Mobile links using code
        LinkDeviceRequestDto linkDto = LinkDeviceRequestDto.builder()
                .code(draft.getPairingCode())
                .build();

        LinkDeviceResponseDto linkResponse = pairingService.linkDevice(linkDto);
        assertNotNull(linkResponse.getAccessToken());
        assertNotNull(linkResponse.getRefreshToken());
        assertEquals(patient.getId(), linkResponse.getPatientId());
        assertEquals("P-55", linkResponse.getAlias());

        // Patient status should now be ACTIVE
        Patient activePatient = patientRepository.findById(draft.getPatientId()).orElseThrow();
        assertEquals(PatientStatus.ACTIVE, activePatient.getStatus());
        assertNotNull(activePatient.getAppLinkedAt());

        // Reusing same code must fail
        assertThrows(InvalidPairingCodeException.class, () -> pairingService.linkDevice(linkDto));

        // 3. Refresh token rotation
        TokenRefreshRequestDto refreshDto = TokenRefreshRequestDto.builder()
                .refreshToken(linkResponse.getRefreshToken())
                .build();

        TokenResponseDto tokenResponse = pairingService.refreshPatientToken(refreshDto);
        assertNotNull(tokenResponse.getAccessToken());
        assertNotNull(tokenResponse.getRefreshToken());
        assertNotEquals(linkResponse.getRefreshToken(), tokenResponse.getRefreshToken());

        // 4. End therapy
        PatientResponseDto endedPatient = patientService.endTherapy(patient.getId(), therapist.getId());
        assertEquals(PatientStatus.ENDED, endedPatient.getStatus());
        assertNotNull(endedPatient.getEndedAt());

        // Ending already ended therapy throws exception
        assertThrows(TherapyAlreadyEndedException.class, () -> patientService.endTherapy(patient.getId(), therapist.getId()));

        // 5. Hard delete (GDPR)
        patientService.deletePatient(patient.getId());
        assertTrue(patientRepository.findById(patient.getId()).isEmpty());
    }

    @Test
    void shouldPromoteDraftWithSamePairingCodeAndHideUnconfirmedDraftFromList() {
        PatientDraftDto draft = patientService.createPatientDraft(therapist.getId());
        assertTrue(patientService.getPatientsForTherapist(therapist.getId()).isEmpty());

        PatientDraftDto confirmed = patientService.confirmNewPatient(
                CreatePatientDto.builder()
                        .draftId(draft.getPatientId())
                        .alias("P-Draft")
                        .therapyStartDate(LocalDate.now())
                        .build(),
                therapist.getId()
        );

        assertEquals(draft.getPatientId(), confirmed.getPatientId());
        assertEquals(draft.getPairingCode(), confirmed.getPairingCode());
        assertEquals(1, patientService.getPatientsForTherapist(therapist.getId()).size());

        LinkDeviceResponseDto linkResponse = pairingService.linkDevice(
                LinkDeviceRequestDto.builder().code(draft.getPairingCode()).build()
        );
        assertEquals(draft.getPatientId(), linkResponse.getPatientId());
        assertEquals("P-Draft", linkResponse.getAlias());

        TokenResponseDto refreshed = pairingService.refreshPatientToken(
                TokenRefreshRequestDto.builder().refreshToken(linkResponse.getRefreshToken()).build()
        );
        assertEquals(draft.getPatientId(), refreshed.getPatientId());
        assertEquals("P-Draft", refreshed.getAlias());
    }
}
