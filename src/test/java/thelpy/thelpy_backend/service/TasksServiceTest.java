package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.config.CreateTaskDto;
import thelpy.thelpy_backend.dto.config.TaskDefinitionDto;
import thelpy.thelpy_backend.dto.task.TaskCompletionDto;
import thelpy.thelpy_backend.dto.task.WeeklyTaskProgressDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.repository.TaskCompletionRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TasksServiceTest {

    @Autowired
    private TasksService tasksService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    private Patient patient;
    private TaskDefinitionDto task;

    @BeforeEach
    void setUp() {
        Therapist therapist = therapistRepository.save(Therapist.builder()
                .email("test.tasks.therapist@example.com")
                .name("Tomasz")
                .surname("Zieliński")
                .build());

        var draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-42").therapyStartDate(LocalDate.now()).build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();

        task = configService.createTask(patient.getId(), CreateTaskDto.builder()
                .title("Codzienny spacer 15 min")
                .kind(TaskKind.RECURRING)
                .daysOfWeek(List.of("MON", "WED", "FRI"))
                .reminderTime("18:00")
                .build());
    }

    @Test
    void shouldCompleteTaskAndBeIdempotentOnSameId() {
        UUID completionId = UUID.randomUUID();
        TaskCompletionDto request = TaskCompletionDto.builder()
                .id(completionId)
                .completionDate(LocalDate.now())
                .note("Poszło dobrze")
                .build();

        // 1st completion
        TaskCompletionDto result1 = tasksService.completeTask(task.getId(), patient.getId(), request);
        assertNotNull(result1);
        assertEquals(completionId, result1.getId());
        assertEquals("Poszło dobrze", result1.getNote());
        assertEquals(1, taskCompletionRepository.findByTaskId(task.getId()).size());

        // 2nd completion with identical client ID (retry / offline sync)
        TaskCompletionDto result2 = tasksService.completeTask(task.getId(), patient.getId(), request);
        assertNotNull(result2);
        assertEquals(completionId, result2.getId());
        // Must not duplicate in database
        assertEquals(1, taskCompletionRepository.findByTaskId(task.getId()).size());
    }

    @Test
    void shouldCalculateWeeklyProgressCorrectly() {
        LocalDate from = LocalDate.of(2026, 3, 2);  // Monday
        LocalDate to = LocalDate.of(2026, 3, 8);    // Sunday
        // Target days: MON (Mar 2), WED (Mar 4), FRI (Mar 6) -> requiredCount = 3

        // Complete 2 of 3
        tasksService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 2))
                .build());

        tasksService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 4))
                .build());

        WeeklyTaskProgressDto progress = tasksService.calculateWeeklyProgress(patient.getId(), from, to);

        assertNotNull(progress);
        assertEquals(1, progress.getTotalTasks());
        assertEquals(0, progress.getCompletedTasks());
        assertEquals(66.7, progress.getOverallProgressPercent(), 0.1);
        assertEquals(1, progress.getItems().size());
        assertEquals(2, progress.getItems().get(0).getCompletedCount());
        assertEquals(3, progress.getItems().get(0).getRequiredCount());
    }

    @Test
    void shouldGetTaskCompletionsHistory() {
        tasksService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 2))
                .note("Notatka 1")
                .build());

        tasksService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 4))
                .note("Notatka 2")
                .build());

        List<TaskCompletionDto> history = tasksService.getTaskCompletionsHistory(
                task.getId(),
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 10)
        );

        assertEquals(2, history.size());
    }
}
