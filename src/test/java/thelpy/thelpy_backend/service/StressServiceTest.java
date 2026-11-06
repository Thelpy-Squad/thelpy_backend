package thelpy.thelpy_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.stress.MomentBucketDto;
import thelpy.thelpy_backend.dto.stress.StressAnalyticsDto;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class StressServiceTest {

    @Autowired
    private StressService stressService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapistRepository therapistRepository;

    private Patient patient;

    @BeforeEach
    void setUp() {
        Therapist therapist = therapistRepository.save(Therapist.builder()
                .email("test.stress.therapist@example.com")
                .name("Krzysztof")
                .surname("Wójcik")
                .build());

        var draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-15").build(),
                therapist.getId()
        );
        patient = patientRepository.findById(draft.getPatientId()).orElseThrow();
    }

    @Test
    void shouldSaveAndAggregateStressMoments() {
        LocalDate weekStart = LocalDate.of(2026, 3, 2);
        LocalDate monday = LocalDate.of(2026, 3, 2);
        LocalDate tuesday = LocalDate.of(2026, 3, 3);

        List<MomentBucketDto> buckets = List.of(
                MomentBucketDto.builder().date(monday).partOfDay(PartOfDay.MORNING).source(MomentSource.WATCH).count(2).build(),
                MomentBucketDto.builder().date(monday).partOfDay(PartOfDay.EVENING).source(MomentSource.MANUAL).count(1).build(),
                MomentBucketDto.builder().date(tuesday).partOfDay(PartOfDay.MIDDAY).source(MomentSource.WATCH).count(4).build()
        );

        stressService.saveMomentStats(patient.getId(), weekStart, buckets);

        // Update Monday morning bucket to 3
        List<MomentBucketDto> updateBuckets = List.of(
                MomentBucketDto.builder().date(monday).partOfDay(PartOfDay.MORNING).source(MomentSource.WATCH).count(3).build()
        );
        stressService.saveMomentStats(patient.getId(), weekStart, updateBuckets);

        // Analyze window Monday to Sunday
        StressAnalyticsDto analytics = stressService.getStressAnalytics(patient.getId(), monday, monday.plusDays(6));

        assertNotNull(analytics);
        // Total: 3 (watch morning) + 1 (manual evening) + 4 (watch midday) = 8
        assertEquals(8, analytics.getTotalMoments());
        assertEquals(7, analytics.getWatchCount());
        assertEquals(1, analytics.getManualCount());
        assertEquals(7, analytics.getDayBars().size());

        // Heatmap should contain all 5 buckets
        assertEquals(5, analytics.getTimeHeatmap().size());

        var morningBucket = analytics.getTimeHeatmap().stream()
                .filter(b -> b.getPartOfDay() == PartOfDay.MORNING)
                .findFirst()
                .orElseThrow();
        assertEquals(3, morningBucket.getCount());
        // 3 / 8 = 37.5%
        assertEquals(37.5, morningBucket.getPercentage(), 0.1);
    }
}
