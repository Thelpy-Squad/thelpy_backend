package thelpy.thelpy_backend.dto.config;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.TaskKind;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateTaskDto {
    private String title;
    private String description;
    private String icon;
    private TaskKind kind;
    private List<String> daysOfWeek;
    private LocalDate dueDate;
    private String reminderTime;
    private Boolean active;
}
