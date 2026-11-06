package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.session.*;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.SessionStatus;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.repository.TherapySessionRepository;
import thelpy.thelpy_backend.repository.TherapySessionSeriesRepository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SessionServiceTest {

    @Autowired
    private SessionService sessionService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapySessionRepository therapySessionRepository;

    @Autowired
    private TherapySessionSeriesRepository therapySessionSeriesRepository;

    private Therapist therapist;
    private Patient patient;

    @BeforeEach
    void setUp() {
        therapist = therapistRepository.save(Therapist.builder()
                .email("test.session.therapist@example.com")
                .name("Michał")
                .surname("Kamiński")
                .build());

        var draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-101").build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();
    }

    @Test
    void shouldCreateSingleVisitAndCancel() {
        CreateVisitDto dto = CreateVisitDto.builder()
                .patientId(patient.getId())
                .startsAt(OffsetDateTime.parse("2026-04-10T15:00:00+02:00"))
                .durationMinutes(50)
                .build();

        CalendarVisitDto visit = sessionService.createSingleVisit(dto, therapist.getId());
        assertNotNull(visit.getId());
        assertEquals("P-101", visit.getPatientAlias());
        assertEquals(SessionStatus.SCHEDULED, visit.getStatus());

        CalendarVisitDto cancelled = sessionService.cancelVisit(visit.getId());
        assertEquals(SessionStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void shouldCreateRecurringSeriesAndGenerateMaterializedSessions() {
        CreateSeriesDto seriesDto = CreateSeriesDto.builder()
                .patientId(patient.getId())
                .startDate(LocalDate.of(2026, 4, 1))
                .startTime("16:00")
                .durationMinutes(50)
                .intervalWeeks(1)
                .numberOfSessions(12)
                .build();

        List<CalendarVisitDto> createdVisits = sessionService.createRecurringSeries(seriesDto, therapist.getId());
        assertEquals(12, createdVisits.size());
        assertNotNull(createdVisits.get(0).getSeriesId());

        assertEquals(1, therapySessionSeriesRepository.findByPatientId(patient.getId()).size());
        assertEquals(12, therapySessionRepository.findByPatientIdOrderByStartsAtAsc(patient.getId()).size());

        // Test deleting series
        sessionService.deleteSeries(createdVisits.get(0).getSeriesId());
        assertEquals(0, therapySessionSeriesRepository.findByPatientId(patient.getId()).size());
        assertEquals(0, therapySessionRepository.findByPatientIdOrderByStartsAtAsc(patient.getId()).size());
    }
}
