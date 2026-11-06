package thelpy.thelpy_backend.dto.homework;

import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeeklyTaskProgressDto {
    private UUID patientId;
    private LocalDate from;
    private LocalDate to;
    private int totalTasks;
    private int completedTasks;
    private double overallProgressPercent;
    private List<TaskProgressItemDto> items;
}
