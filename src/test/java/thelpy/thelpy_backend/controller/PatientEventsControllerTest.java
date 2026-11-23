package thelpy.thelpy_backend.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import thelpy.thelpy_backend.dto.config.CreateTaskDto;
import thelpy.thelpy_backend.dto.config.UpdateGeneralConfigDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.dto.session.CreateSeriesDto;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.events.PatientEventBroker;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PatientEventsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PatientService patientService;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private PatientEventBroker patientEventBroker;

    private Therapist therapist;
    private UUID patientId;
    private String therapistToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("sse-" + UUID.randomUUID() + "@example.com")
                .name("Ewa")
                .surname("Kowalska")
                .build());
        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());

        PatientDraftDto draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-SSE").build(),
                therapist.getId()
        );
        patientId = draft.getPatientId();
        patientToken = jwtTokenService.generateAccessToken(patientId);
    }

    @AfterEach
    void tearDown() {
        if (patientId != null && patientRepository.existsById(patientId)) {
            patientService.deletePatient(patientId);
        }
        if (therapist != null && therapistRepository.existsById(therapist.getId())) {
            therapistRepository.deleteById(therapist.getId());
        }
    }

    @Test
    void shouldStreamEventsAndRejectDeletedPatientWith401() throws Exception {
        MvcResult sseResult = mockMvc.perform(get("/patient/events")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(request().asyncStarted())
                .andReturn();

        assertEquals(1, patientEventBroker.activeSubscriberCount(patientId));

        UpdateGeneralConfigDto configDto = UpdateGeneralConfigDto.builder()
                .widgetMoments(false)
                .build();
        mockMvc.perform(put("/patients/" + patientId + "/config")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(configDto)))
                .andExpect(status().isOk());

        CreateTaskDto taskDto = CreateTaskDto.builder()
                .title("Nowe zadanie SSE")
                .kind(TaskKind.ONCE)
                .dueDate(LocalDate.now().plusDays(1))
                .reminderTime("18:00")
                .build();
        mockMvc.perform(post("/patients/" + patientId + "/config/tasks")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskDto)))
                .andExpect(status().isCreated());

        CreateSeriesDto seriesDto = CreateSeriesDto.builder()
                .patientId(patientId)
                .startDate(LocalDate.now().plusDays(2))
                .startTime("14:00")
                .durationMinutes(50)
                .intervalWeeks(1)
                .numberOfSessions(2)
                .build();
        String seriesJson = mockMvc.perform(post("/visits/series")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(seriesDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String seriesId = objectMapper.readTree(seriesJson).get(0).get("seriesId").asText();

        mockMvc.perform(delete("/visits/series/" + seriesId)
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/patients/" + patientId)
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isNoContent());

        assertEquals(0, patientEventBroker.activeSubscriberCount(patientId));

        String body = sseResult.getResponse().getContentAsString();
        org.hamcrest.MatcherAssert.assertThat(body, containsString("event:CONNECTED"));
        org.hamcrest.MatcherAssert.assertThat(body, containsString("event:CONFIG_UPDATED"));
        org.hamcrest.MatcherAssert.assertThat(body, containsString("event:TASKS_UPDATED"));
        org.hamcrest.MatcherAssert.assertThat(body, containsString("event:SESSIONS_UPDATED"));
        org.hamcrest.MatcherAssert.assertThat(body, containsString("event:PATIENT_DELETED"));

        // Unexpired JWT for a deleted patient must immediately return 401 PATIENT_DELETED
        mockMvc.perform(get("/patient/config")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("PATIENT_DELETED")));

        mockMvc.perform(get("/patient/events")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("PATIENT_DELETED")));
    }
}
