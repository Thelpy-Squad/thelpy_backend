package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.config.CreateTaskDto;
import thelpy.thelpy_backend.dto.config.TaskDefinitionDto;
import thelpy.thelpy_backend.dto.homework.TaskCompletionDto;
import thelpy.thelpy_backend.dto.homework.WeeklyTaskProgressDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.repository.HomeworkCompletionRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class HomeworkServiceTest {

    @Autowired
    private HomeworkService homeworkService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private HomeworkCompletionRepository homeworkCompletionRepository;

    private Patient patient;
    private TaskDefinitionDto task;

    @BeforeEach
    void setUp() {
        Therapist therapist = therapistRepository.save(Therapist.builder()
                .email("test.homework.therapist@example.com")
                .name("Tomasz")
                .surname("Zieliński")
                .build());

        var draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-42").therapyStartDate(LocalDate.now()).build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();

        task = configService.createTask(patient.getId(), CreateTaskDto.builder()
                .title("Dziennik myśli")
                .kind(TaskKind.RECURRING)
                .daysOfWeek(List.of("MON", "WED", "FRI"))
                .build());
    }

    @Test
    void shouldCompleteTaskWithIdempotency() {
        UUID completionId = UUID.randomUUID();
        LocalDate completionDate = LocalDate.now();

        TaskCompletionDto request = TaskCompletionDto.builder()
                .id(completionId)
                .completionDate(completionDate)
                .note("Poszło dobrze")
                .build();

        // 1st completion
        TaskCompletionDto result1 = homeworkService.completeTask(task.getId(), patient.getId(), request);
        assertNotNull(result1);
        assertEquals(completionId, result1.getId());
        assertEquals("Poszło dobrze", result1.getNote());
        assertEquals(1, homeworkCompletionRepository.findByTaskId(task.getId()).size());

        // 2nd completion with identical client ID (retry / offline sync)
        TaskCompletionDto result2 = homeworkService.completeTask(task.getId(), patient.getId(), request);
        assertNotNull(result2);
        assertEquals(completionId, result2.getId());
        // Must not duplicate in database
        assertEquals(1, homeworkCompletionRepository.findByTaskId(task.getId()).size());
    }

    @Test
    void shouldCalculateWeeklyProgress() {
        // Assume from Monday 2026-03-02 to Sunday 2026-03-08
        LocalDate from = LocalDate.of(2026, 3, 2); // Monday
        LocalDate to = LocalDate.of(2026, 3, 8);   // Sunday
        // Target days: MON (Mar 2), WED (Mar 4), FRI (Mar 6) -> requiredCount = 3

        // Complete 2 of 3
        homeworkService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 2))
                .build());

        homeworkService.completeTask(task.getId(), patient.getId(), TaskCompletionDto.builder()
                .id(UUID.randomUUID())
                .completionDate(LocalDate.of(2026, 3, 4))
                .build());

        WeeklyTaskProgressDto progress = homeworkService.calculateWeeklyProgress(patient.getId(), from, to);

        assertNotNull(progress);
        assertEquals(1, progress.getTotalTasks());
        assertEquals(1, progress.getItems().size());

        var item = progress.getItems().get(0);
        assertEquals("Dziennik myśli", item.getTitle());
        assertEquals(3, item.getRequiredCount());
        assertEquals(2, item.getCompletedCount());
        // 2/3 = 66.7%
        assertEquals(66.7, item.getProgressPercent(), 0.1);
        assertEquals(66.7, progress.getOverallProgressPercent(), 0.1);
    }
}
