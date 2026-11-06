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
import thelpy.thelpy_backend.dto.config.TaskDefinitionDto;
import thelpy.thelpy_backend.dto.homework.TaskCompletionDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.ConfigService;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HomeworkControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PatientService patientService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private Therapist therapist;
    private Patient patient;
    private TaskDefinitionDto task;
    private String therapistToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("dr.homework@example.com")
                .name("Jan")
                .surname("Kowalski")
                .build());

        PatientDraftDto draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-77").build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();

        task = configService.createTask(patient.getId(), CreateTaskDto.builder()
                .title("Wieczorny spacer")
                .kind(TaskKind.RECURRING)
                .daysOfWeek(List.of("MON", "WED", "FRI"))
                .build());

        therapistToken = jwtTokenService.generateTherapistToken(therapist.getId());
        patientToken = jwtTokenService.generateAccessToken(patient.getId());
    }

    @Test
    void shouldCompleteTaskFromMobileAndGetWeeklyProgressOnWeb() throws Exception {
        // 1. Mobile gets tasks
        mockMvc.perform(get("/patient/tasks")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks", hasSize(1)))
                .andExpect(jsonPath("$.tasks[0].title", is("Wieczorny spacer")));

        // 2. Mobile records completion
        UUID completionId = UUID.randomUUID();
        TaskCompletionDto completionDto = TaskCompletionDto.builder()
                .id(completionId)
                .completionDate(LocalDate.now())
                .note("Udało się 30 minut")
                .build();

        mockMvc.perform(post("/patient/tasks/" + task.getId() + "/completions")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(completionDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(completionId.toString())))
                .andExpect(jsonPath("$.note", is("Udało się 30 minut")));

        // 3. Web therapist checks weekly progress
        mockMvc.perform(get("/patients/" + patient.getId() + "/homework/progress")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks", is(1)))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].completedCount", is(1)));

        // 4. Web therapist checks completion history
        mockMvc.perform(get("/patients/" + patient.getId() + "/homework/" + task.getId() + "/completions")
                        .header("Authorization", "Bearer " + therapistToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].note", is("Udało się 30 minut")));
    }
}
