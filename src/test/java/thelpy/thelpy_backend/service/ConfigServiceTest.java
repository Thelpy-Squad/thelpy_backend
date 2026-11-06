package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.config.*;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.EmotionValence;
import thelpy.thelpy_backend.entity.enums.PatientStatus;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ConfigServiceTest {

    @Autowired
    private ConfigService configService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapistRepository therapistRepository;

    private Therapist therapist;
    private Patient patient;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("test.config.therapist@example.com")
                .name("Anna")
                .surname("Nowak")
                .title("dr")
                .build());

        var draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-99").therapyStartDate(LocalDate.now()).build(),
                therapist.getId()
        );

        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();
    }

    @Test
    void shouldGetAndUpdateGeneralConfigAndBumpVersion() {
        GeneralConfigDto initialConfig = configService.getGeneralConfig(patient.getId());
        assertNotNull(initialConfig);
        assertEquals(1, initialConfig.getVersion());
        assertTrue(initialConfig.getWidgetMoments());
        assertEquals("dr Anna Nowak", initialConfig.getTherapistDisplayName());

        UpdateGeneralConfigDto updateDto = UpdateGeneralConfigDto.builder()
                .widgetMoments(false)
                .quietHoursStart("23:00")
                .build();

        GeneralConfigDto updatedConfig = configService.updateGeneralConfig(patient.getId(), updateDto);
        assertEquals(2, updatedConfig.getVersion());
        assertFalse(updatedConfig.getWidgetMoments());
        assertEquals("23:00", updatedConfig.getQuietHoursStart());
    }

    @Test
    void shouldGetAndUpdateNoteSectionsAndBumpVersion() {
        List<NoteSectionDto> initialSections = configService.getNoteSections(patient.getId());
        assertEquals(3, initialSections.size()); // week, feelings, talk

        List<NoteSectionDto> newSections = List.of(
                NoteSectionDto.builder().key("custom_goals").title("Moje cele").custom(true).sortOrder(0).build(),
                NoteSectionDto.builder().key("week").title("Mój tydzień").custom(false).sortOrder(1).build()
        );

        List<NoteSectionDto> updatedSections = configService.updateNoteSections(patient.getId(), newSections);
        assertEquals(2, updatedSections.size());
        assertEquals("custom_goals", updatedSections.get(0).getKey());

        GeneralConfigDto config = configService.getGeneralConfig(patient.getId());
        assertEquals(2, config.getVersion());
    }

    @Test
    void shouldGetAndUpdateEmotionsAndBumpVersion() {
        List<PatientEmotionDto> initialEmotions = configService.getPatientEmotions(patient.getId());
        assertEquals(6, initialEmotions.size());

        List<PatientEmotionDto> newEmotions = List.of(
                PatientEmotionDto.builder().key("calm").name("Spokój").valence(EmotionValence.POSITIVE).sortOrder(0).build(),
                PatientEmotionDto.builder().key("fear").name("Strach").valence(EmotionValence.NEGATIVE).sortOrder(1).build()
        );

        List<PatientEmotionDto> updatedEmotions = configService.updatePatientEmotions(patient.getId(), newEmotions);
        assertEquals(2, updatedEmotions.size());

        GeneralConfigDto config = configService.getGeneralConfig(patient.getId());
        assertEquals(2, config.getVersion());
    }

    @Test
    void shouldCreateUpdateAndArchiveHomeworkTasks() {
        CreateTaskDto createTaskDto = CreateTaskDto.builder()
                .title("Wieczorny spacer")
                .kind(TaskKind.RECURRING)
                .daysOfWeek(List.of("MON", "WED", "FRI"))
                .reminderTime("20:00")
                .build();

        TaskDefinitionDto createdTask = configService.createTask(patient.getId(), createTaskDto);
        assertNotNull(createdTask.getId());
        assertEquals("Wieczorny spacer", createdTask.getTitle());
        assertTrue(createdTask.getActive());
        assertEquals(List.of("MON", "WED", "FRI"), createdTask.getDaysOfWeek());

        GeneralConfigDto configAfterCreate = configService.getGeneralConfig(patient.getId());
        assertEquals(2, configAfterCreate.getVersion());

        // Update task
        UpdateTaskDto updateTaskDto = UpdateTaskDto.builder()
                .title("Poranny spacer")
                .build();
        TaskDefinitionDto updatedTask = configService.updateTask(createdTask.getId(), updateTaskDto);
        assertEquals("Poranny spacer", updatedTask.getTitle());

        GeneralConfigDto configAfterUpdate = configService.getGeneralConfig(patient.getId());
        assertEquals(3, configAfterUpdate.getVersion());

        // Archive task
        TaskDefinitionDto archivedTask = configService.archiveOrRestoreTask(createdTask.getId(), false);
        assertFalse(archivedTask.getActive());

        List<TaskDefinitionDto> activeTasks = configService.getTaskDefinitions(patient.getId(), true);
        assertTrue(activeTasks.isEmpty());

        List<TaskDefinitionDto> allTasks = configService.getTaskDefinitions(patient.getId(), false);
        assertEquals(1, allTasks.size());
    }
}
