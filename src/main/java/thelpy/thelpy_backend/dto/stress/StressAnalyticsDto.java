package thelpy.thelpy_backend.dto.stress;

import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StressAnalyticsDto {
    private UUID patientId;
    private LocalDate from;
    private LocalDate to;
    private int totalMoments;
    private int previousPeriodMoments;
    private Double momentsChangePercent;
    private int watchCount;
    private int manualCount;
    private List<DayBarDto> dayBars;
    private List<TimeHeatmapDto> timeHeatmap;
}
