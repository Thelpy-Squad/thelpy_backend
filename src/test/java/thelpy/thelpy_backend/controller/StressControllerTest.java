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
import thelpy.thelpy_backend.dto.stress.MomentBucketDto;
import thelpy.thelpy_backend.dto.stress.MomentStatsRequestDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
                .email("dr.stress@example.com")
                .passwordHash("hashed")
                .name("Jane")
                .surname("Stress")
                .build());
        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());

        PatientDraftDto confirmed = patientService.confirmNewPatient(CreatePatientDto.builder()
                .alias("Stress Patient")
                .build(), therapist.getId());

        patient = patientRepository.findById(confirmed.getPatientId()).orElseThrow();
        patientToken = jwtTokenService.generateAccessToken(patient.getId());
    }

    @Test
    void shouldUploadMomentStatsOnMonday() throws Exception {
        LocalDate monday = LocalDate.of(2026, 11, 2); // Monday
        MomentStatsRequestDto req = MomentStatsRequestDto.builder()
                .buckets(List.of(
                        MomentBucketDto.builder()
                                .date(monday)
                                .partOfDay(PartOfDay.MORNING)
                                .source(MomentSource.MANUAL)
                                .count(3)
                                .build(),
                        MomentBucketDto.builder()
                                .date(monday)
                                .partOfDay(PartOfDay.EVENING)
                                .source(MomentSource.WATCH)
                                .count(2)
                                .build()
                ))
                .build();

        mockMvc.perform(put("/patient/moment-stats/" + monday)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNoContent());

        // Verify therapist can read aggregated analytics
        mockMvc.perform(get("/patients/" + patient.getId() + "/stress")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMoments", is(5)))
                .andExpect(jsonPath("$.manualCount", is(3)))
                .andExpect(jsonPath("$.watchCount", is(2)));
    }

    @Test
    void shouldRejectMomentStatsWhenNotMonday() throws Exception {
        LocalDate tuesday = LocalDate.of(2026, 11, 3); // Tuesday
        MomentStatsRequestDto req = MomentStatsRequestDto.builder()
                .buckets(List.of(
                        MomentBucketDto.builder()
                                .date(tuesday)
                                .partOfDay(PartOfDay.MORNING)
                                .source(MomentSource.MANUAL)
                                .count(1)
                                .build()
                ))
                .build();

        mockMvc.perform(put("/patient/moment-stats/" + tuesday)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code", is("INVALID_INPUT")))
                .andExpect(jsonPath("$.detail", containsString("must be a Monday")));
    }
}
