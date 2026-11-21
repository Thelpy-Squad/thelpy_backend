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
import thelpy.thelpy_backend.dto.config.CreateTaskDto;
import thelpy.thelpy_backend.dto.config.NoteSectionDto;
import thelpy.thelpy_backend.dto.config.PatientEmotionDto;
import thelpy.thelpy_backend.dto.config.UpdateGeneralConfigDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.EmotionValence;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConfigControllerTest {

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
    private Patient patient;
    private String therapistToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("dr.anna@example.com")
                .name("Anna")
                .surname("Nowak")
                .title("dr")
                .build());

        PatientDraftDto draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-88").build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();

        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());
        patientToken = jwtTokenService.generateAccessToken(patient.getId());
    }

    @Test
    void shouldServeModularConfigForMobilePatient() throws Exception {
        // 1. General Config & Widgets
        mockMvc.perform(get("/patient/config")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is(1)))
                .andExpect(jsonPath("$.alias", is("P-88")))
                .andExpect(jsonPath("$.widgetMoments", is(true)))
                .andExpect(jsonPath("$.widgetTasks", is(true)));

        // 2. Note Sections
        mockMvc.perform(get("/patient/config/notes")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].key", is("week")));

        // 3. Emotions
        mockMvc.perform(get("/patient/config/emotions")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].key", is("calm")))
                .andExpect(jsonPath("$[0].label", is("Spokój")));

        // 4. Tasks Config
        mockMvc.perform(get("/patient/config/tasks")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks", hasSize(0)));

        // 5. Legacy / Full config endpoint fallback
        mockMvc.perform(get("/patient/config?legacy=true")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is(1)))
                .andExpect(jsonPath("$.widgets", hasSize(4)))
                .andExpect(jsonPath("$.noteSections", hasSize(3)));
    }

    @Test
    void shouldAllowTherapistToManageModularConfigAndBumpVersion() throws Exception {
        // 1. Update general config & widget toggle
        UpdateGeneralConfigDto updateDto = UpdateGeneralConfigDto.builder()
                .widgetMoments(false)
                .quietHoursStart("23:00")
                .build();

        mockMvc.perform(put("/patients/" + patient.getId() + "/config")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is(2)))
                .andExpect(jsonPath("$.widgetMoments", is(false)))
                .andExpect(jsonPath("$.quietHoursStart", is("23:00")));

        // 2. Update note sections
        List<NoteSectionDto> newSections = List.of(
                NoteSectionDto.builder().key("goals").title("Moje cele").custom(true).sortOrder(0).build()
        );

        mockMvc.perform(put("/patients/" + patient.getId() + "/config/notes")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newSections)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].key", is("goals")));

        // 3. Create task definition
        CreateTaskDto taskDto = CreateTaskDto.builder()
                .title("Wieczorne ćwiczenie oddechu")
                .kind(TaskKind.RECURRING)
                .daysOfWeek(List.of("MON", "WED", "FRI"))
                .reminderTime("21:30")
                .build();

        String createdTaskStr = mockMvc.perform(post("/patients/" + patient.getId() + "/config/tasks")
                        .header("Authorization", "Bearer " + therapistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(taskDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Wieczorne ćwiczenie oddechu")))
                .andReturn().getResponse().getContentAsString();

        var createdTaskNode = objectMapper.readTree(createdTaskStr);
        String taskId = createdTaskNode.get("id").asText();

        // 4. Archive task
        mockMvc.perform(patch("/patients/" + patient.getId() + "/config/tasks/" + taskId + "/archive?active=false")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));

        // Verify version on patient side is bumped
        mockMvc.perform(get("/patient/config")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version", is(5)));
    }
}
