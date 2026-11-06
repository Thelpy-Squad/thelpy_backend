package thelpy.thelpy_backend.dto.homework;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.TaskKind;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskProgressItemDto {
    private UUID taskId;
    private String title;
    private TaskKind kind;
    private String icon;
    private int requiredCount;
    private int completedCount;
    private double progressPercent;
    private List<String> daysOfWeek;
    private List<LocalDate> completionDates;
}
