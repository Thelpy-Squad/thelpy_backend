package thelpy.thelpy_backend.controller;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.dto.session.CreateVisitDto;
import thelpy.thelpy_backend.dto.session.UpdateVisitDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.SessionStatus;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.SessionService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SessionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private Therapist therapist;
    private String therapistToken;
    private Patient patient;
    private String patientToken;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("dr.session@example.com")
                .passwordHash("hashed")
                .name("Dr.")
                .surname("Session")
                .build());
        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());

        PatientDraftDto confirmed = patientService.confirmNewPatient(CreatePatientDto.builder()
                .alias("Session Patient")
                .build(), therapist.getId());

        patient = patientRepository.findById(confirmed.getPatientId()).orElseThrow();
        patientToken = jwtTokenService.generateAccessToken(patient.getId());
    }

    @Test
    void shouldCreateAndRetrieveVisits() throws Exception {
        OffsetDateTime startsAt = OffsetDateTime.now().plusDays(2).withMinute(0).withSecond(0).withNano(0);
        CreateVisitDto createDto = CreateVisitDto.builder()
                .patientId(patient.getId())
                .startsAt(startsAt)
                .durationMinutes(50)
                .build();

        String response = mockMvc.perform(post("/visits")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.patientAlias", is("Session Patient")))
                .andReturn().getResponse().getContentAsString();

        // Therapist calendar fetch
        mockMvc.perform(get("/visits")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Patient upcoming sessions fetch
        mockMvc.perform(get("/patient/sessions/upcoming")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].scheduledAt", notNullValue()))
                .andExpect(jsonPath("$[0].status", is("SCHEDULED")))
                .andExpect(jsonPath("$[0].durationMinutes", is(50)));
    }

    @Test
    void shouldUpdateAndCancelVisit() throws Exception {
        OffsetDateTime startsAt = OffsetDateTime.now().plusDays(3);
        var visit = sessionService.createSingleVisit(CreateVisitDto.builder()
                .patientId(patient.getId())
                .startsAt(startsAt)
                .durationMinutes(50)
                .build(), therapist.getId());

        UpdateVisitDto updateDto = UpdateVisitDto.builder()
                .durationMinutes(60)
                .status(SessionStatus.COMPLETED)
                .build();

        mockMvc.perform(put("/visits/" + visit.getId())
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes", is(60)))
                .andExpect(jsonPath("$.status", is("COMPLETED")));

        mockMvc.perform(delete("/visits/" + visit.getId())
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
    }
}
