package thelpy.thelpy_backend.controller;

import com.jayway.jsonpath.JsonPath;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.LinkDeviceRequestDto;
import thelpy.thelpy_backend.dto.auth.TokenRefreshRequestDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.TherapySession;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.repository.TherapySessionRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * The mobile client parses responses strictly against api-specification.yaml (required fields are
 * non-null in its generated models), so a missing or renamed field breaks the whole sync.
 * These tests walk the mobile flow and pin the field names the spec requires.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MobileContractTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PatientService patientService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private TherapySessionRepository therapySessionRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private Therapist therapist;
    private PatientDraftDto draft;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("dr.contract@example.com")
                .name("Ola")
                .surname("Kowal")
                .build());
        draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-27").build(),
                therapist.getId()
        );
    }

    @Test
    void tokenRefreshReturnsPatientIdAndAlias() throws Exception {
        String linkBody = mockMvc.perform(post("/patient/link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LinkDeviceRequestDto(draft.getPairingCode()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId", is(draft.getPatientId().toString())))
                .andExpect(jsonPath("$.alias", is("P-27")))
                .andReturn().getResponse().getContentAsString();
        String refreshToken = JsonPath.read(linkBody, "$.refreshToken");

        mockMvc.perform(post("/patient/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TokenRefreshRequestDto(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", not(emptyOrNullString())))
                .andExpect(jsonPath("$.refreshToken", not(emptyOrNullString())))
                .andExpect(jsonPath("$.expiresIn", greaterThan(0)))
                .andExpect(jsonPath("$.patientId", is(draft.getPatientId().toString())))
                .andExpect(jsonPath("$.alias", is("P-27")));
    }

    @Test
    void emotionsUseLabel() throws Exception {
        String patientToken = jwtTokenService.generateAccessToken(draft.getPatientId());

        mockMvc.perform(get("/patient/config/emotions")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].key", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].label", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].valence", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].name").doesNotExist());
    }

    @Test
    void therapistCanStillSendEmotionsWithLegacyNameField() throws Exception {
        String therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());

        mockMvc.perform(put("/patients/" + draft.getPatientId() + "/config/emotions")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"key\":\"calm\",\"name\":\"Spokój\",\"valence\":\"POSITIVE\"}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label", is("Spokój")));
    }

    @Test
    void upcomingSessionsUseScheduledAtAndStatus() throws Exception {
        therapySessionRepository.save(TherapySession.builder()
                .patientId(draft.getPatientId())
                .therapistId(therapist.getId())
                .startsAt(OffsetDateTime.now().plusDays(2).withNano(0))
                .durationMinutes(50)
                .build());
        String patientToken = jwtTokenService.generateAccessToken(draft.getPatientId());

        mockMvc.perform(get("/patient/sessions/upcoming")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].scheduledAt", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].durationMinutes", is(50)))
                .andExpect(jsonPath("$[0].status", is("SCHEDULED")))
                .andExpect(jsonPath("$[0].startsAt").doesNotExist());
    }
}
