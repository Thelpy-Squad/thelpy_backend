package thelpy.thelpy_backend.dto.stress;

import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DayBarDto {
    private String dayOfWeek;
    private LocalDate date;
    private int watchCount;
    private int manualCount;
    private int totalCount;
}
