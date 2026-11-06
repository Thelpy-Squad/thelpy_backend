package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.stress.*;
import thelpy.thelpy_backend.entity.StressMoment;
import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.mapper.StressMapper;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.StressMomentRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class StressService {

    private final StressMomentRepository stressMomentRepository;
    private final PatientRepository patientRepository;
    private final StressMapper stressMapper;

    public void saveMomentStats(UUID patientId, LocalDate weekStart, List<MomentBucketDto> buckets) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        if (buckets == null || buckets.isEmpty()) {
            return;
        }

        for (MomentBucketDto bucket : buckets) {
            Optional<StressMoment> existing = stressMomentRepository
                    .findByPatientIdAndDateAndPartOfDayAndSource(
                            patientId,
                            bucket.getDate(),
                            bucket.getPartOfDay(),
                            bucket.getSource()
                    );

            if (existing.isPresent()) {
                StressMoment moment = existing.get();
                moment.setCount(bucket.getCount());
                moment.setWeekStart(weekStart);
                stressMomentRepository.save(moment);
            } else {
                StressMoment moment = stressMapper.toMomentEntity(patientId, weekStart, bucket);
                stressMomentRepository.save(moment);
            }
        }
    }

    @Transactional(readOnly = true)
    public StressAnalyticsDto getStressAnalytics(UUID patientId, LocalDate from, LocalDate to) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        if (from == null) from = LocalDate.now().minusDays(6);
        if (to == null) to = LocalDate.now();

        List<StressMoment> currentMoments = stressMomentRepository
                .findByPatientIdAndDateBetween(patientId, from, to);

        int totalMoments = 0;
        int watchCount = 0;
        int manualCount = 0;

        for (StressMoment m : currentMoments) {
            int count = m.getCount() != null ? m.getCount() : 0;
            totalMoments += count;
            if (m.getSource() == MomentSource.WATCH) {
                watchCount += count;
            } else if (m.getSource() == MomentSource.MANUAL) {
                manualCount += count;
            }
        }

        // Previous period calculation for trend comparison
        long periodDays = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate prevFrom = from.minusDays(periodDays);
        LocalDate prevTo = from.minusDays(1);

        List<StressMoment> prevMoments = stressMomentRepository
                .findByPatientIdAndDateBetween(patientId, prevFrom, prevTo);

        int previousPeriodMoments = prevMoments.stream()
                .mapToInt(m -> m.getCount() != null ? m.getCount() : 0)
                .sum();

        Double changePercent = null;
        if (previousPeriodMoments > 0) {
            double change = ((totalMoments - previousPeriodMoments) * 100.0) / previousPeriodMoments;
            changePercent = Math.round(change * 10.0) / 10.0;
        }

        // Day Bars (breakdown per date in [from, to])
        Map<LocalDate, List<StressMoment>> momentsByDate = currentMoments.stream()
                .collect(Collectors.groupingBy(StressMoment::getDate));

        List<DayBarDto> dayBars = new ArrayList<>();
        LocalDate cur = from;
        while (!cur.isAfter(to)) {
            List<StressMoment> dayMoments = momentsByDate.getOrDefault(cur, Collections.emptyList());
            int dayWatch = 0;
            int dayManual = 0;
            for (StressMoment m : dayMoments) {
                int c = m.getCount() != null ? m.getCount() : 0;
                if (m.getSource() == MomentSource.WATCH) dayWatch += c;
                else if (m.getSource() == MomentSource.MANUAL) dayManual += c;
            }

            dayBars.add(DayBarDto.builder()
                    .date(cur)
                    .dayOfWeek(formatDayOfWeekShort(cur.getDayOfWeek()))
                    .watchCount(dayWatch)
                    .manualCount(dayManual)
                    .totalCount(dayWatch + dayManual)
                    .build());

            cur = cur.plusDays(1);
        }

        // Time Heatmap (5 buckets: NIGHT, MORNING, MIDDAY, AFTERNOON, EVENING)
        Map<PartOfDay, Integer> countsByPartOfDay = new EnumMap<>(PartOfDay.class);
        for (PartOfDay pod : PartOfDay.values()) {
            countsByPartOfDay.put(pod, 0);
        }
        for (StressMoment m : currentMoments) {
            int c = m.getCount() != null ? m.getCount() : 0;
            countsByPartOfDay.merge(m.getPartOfDay(), c, Integer::sum);
        }

        final int fixedTotal = totalMoments;
        List<TimeHeatmapDto> timeHeatmap = Arrays.stream(PartOfDay.values())
                .map(pod -> {
                    int count = countsByPartOfDay.get(pod);
                    double percent = fixedTotal > 0
                            ? Math.round((count * 100.0 / fixedTotal) * 10.0) / 10.0
                            : 0.0;
                    return TimeHeatmapDto.builder()
                            .partOfDay(pod)
                            .count(count)
                            .percentage(percent)
                            .build();
                })
                .collect(Collectors.toList());

        return StressAnalyticsDto.builder()
                .patientId(patientId)
                .from(from)
                .to(to)
                .totalMoments(totalMoments)
                .previousPeriodMoments(previousPeriodMoments)
                .momentsChangePercent(changePercent)
                .watchCount(watchCount)
                .manualCount(manualCount)
                .dayBars(dayBars)
                .timeHeatmap(timeHeatmap)
                .build();
    }

    private String formatDayOfWeekShort(java.time.DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "MON";
            case TUESDAY -> "TUE";
            case WEDNESDAY -> "WED";
            case THURSDAY -> "THU";
            case FRIDAY -> "FRI";
            case SATURDAY -> "SAT";
            case SUNDAY -> "SUN";
        };
    }
}
