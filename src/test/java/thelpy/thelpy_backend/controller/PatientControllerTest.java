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
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PatientControllerTest {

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
                .email("dr.smith@example.com")
                .passwordHash("hashed")
                .name("John")
                .surname("Smith")
                .build());
        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());

        PatientDraftDto confirmed = patientService.confirmNewPatient(CreatePatientDto.builder()
                .alias("Patient Blue")
                .build(), therapist.getId());

        patient = patientRepository.findById(confirmed.getPatientId()).orElseThrow();
        patientToken = jwtTokenService.generateAccessToken(patient.getId());
    }

    @Test
    void shouldGetPatientsForTherapist() throws Exception {
        mockMvc.perform(get("/patients")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].alias", notNullValue()));
    }

    @Test
    void shouldGetPatientById() throws Exception {
        mockMvc.perform(get("/patients/" + patient.getId())
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(patient.getId().toString())))
                .andExpect(jsonPath("$.alias", is("Patient Blue")));
    }

    @Test
    void shouldReturn404WhenPatientNotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();
        mockMvc.perform(get("/patients/" + nonExistentId)
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("NOT_FOUND")));
    }

    @Test
    void shouldCreatePatientDraft() throws Exception {
        mockMvc.perform(post("/patients/draft")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientId", notNullValue()))
                .andExpect(jsonPath("$.pairingCode", notNullValue()));
    }

    @Test
    void shouldEndTherapy() throws Exception {
        mockMvc.perform(post("/patients/" + patient.getId() + "/end")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ENDED")));
    }

    @Test
    void shouldGetAndRegeneratePairingCode() throws Exception {
        mockMvc.perform(get("/patients/" + patient.getId() + "/pairing")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId", is(patient.getId().toString())));

        mockMvc.perform(post("/patients/" + patient.getId() + "/pairing")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pairingCode", notNullValue()));
    }

    @Test
    void shouldDeletePatientAccountByPatient() throws Exception {
        mockMvc.perform(delete("/patient")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNoContent());

        // Verify patient is removed
        org.junit.jupiter.api.Assertions.assertFalse(patientRepository.existsById(patient.getId()));
    }

    @Test
    void shouldDeletePatientByTherapist() throws Exception {
        mockMvc.perform(delete("/patients/" + patient.getId())
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertFalse(patientRepository.existsById(patient.getId()));
    }
}
