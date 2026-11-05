package thelpy.thelpy_backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.entity.*;
import thelpy.thelpy_backend.entity.enums.*;
import thelpy.thelpy_backend.repository.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ThelpyBackendApplicationTests {

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapySessionRepository therapySessionRepository;

    @Autowired
    private StressMomentRepository stressMomentRepository;

    @Autowired
    private HomeworkTaskRepository homeworkTaskRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldPersistAndRetrieveEntities() {
        // 1. Therapist
        Therapist therapist = Therapist.builder()
                .email("marta.wisniewska@example.com")
                .name("Marta")
                .surname("Wiśniewska")
                .title("dr")
                .build();
        therapist = therapistRepository.saveAndFlush(therapist);
        assertNotNull(therapist.getId());
        assertNotNull(therapist.getCreatedAt());

        // 2. Patient
        Patient patient = Patient.builder()
                .therapistId(therapist.getId())
                .alias("P-27")
                .status(PatientStatus.ACTIVE)
                .therapyStartDate(LocalDate.of(2026, 3, 1))
                .build();
        patient = patientRepository.saveAndFlush(patient);
        assertNotNull(patient.getId());
        assertNotNull(patient.getCreatedAt());
        assertNotNull(patient.getUpdatedAt());

        // 3. TherapySession
        TherapySession session = TherapySession.builder()
                .patientId(patient.getId())
                .therapistId(therapist.getId())
                .startsAt(OffsetDateTime.parse("2026-03-05T17:00:00+01:00"))
                .durationMinutes(50)
                .status(SessionStatus.SCHEDULED)
                .build();
        session = therapySessionRepository.saveAndFlush(session);
        assertNotNull(session.getId());

        // 4. StressMoment
        StressMoment moment = StressMoment.builder()
                .patientId(patient.getId())
                .weekStart(LocalDate.of(2026, 3, 2))
                .date(LocalDate.of(2026, 3, 3))
                .partOfDay(PartOfDay.MORNING)
                .source(MomentSource.WATCH)
                .count(3)
                .build();
        moment = stressMomentRepository.saveAndFlush(moment);
        assertNotNull(moment.getId());

        // 5. HomeworkTask
        HomeworkTask task = HomeworkTask.builder()
                .patientId(patient.getId())
                .title("Oddech 4-7-8")
                .kind(TaskKind.RECURRING)
                .daysOfWeek("MON,WED,FRI")
                .reminderTime("21:00")
                .active(true)
                .agreedOn(LocalDate.of(2026, 3, 1))
                .build();
        task = homeworkTaskRepository.saveAndFlush(task);
        assertNotNull(task.getId());

        // Query verification
        Optional<Therapist> foundTherapist = therapistRepository.findByEmail("marta.wisniewska@example.com");
        assertTrue(foundTherapist.isPresent());
        assertEquals("Wiśniewska", foundTherapist.get().getSurname());

        assertEquals(1, patientRepository.findByTherapistId(therapist.getId()).size());
        assertEquals(1, therapySessionRepository.findByPatientIdOrderByStartsAtAsc(patient.getId()).size());
        assertEquals(1, stressMomentRepository.findByPatientIdAndWeekStart(patient.getId(), LocalDate.of(2026, 3, 2)).size());
        assertEquals(1, homeworkTaskRepository.findByPatientIdAndActive(patient.getId(), true).size());
    }
}
