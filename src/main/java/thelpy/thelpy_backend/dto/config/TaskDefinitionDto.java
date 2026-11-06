package thelpy.thelpy_backend.dto.config;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.TaskKind;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskDefinitionDto {
    private UUID id;
    private UUID patientId;
    private String title;
    private String description;
    private String icon;
    private TaskKind kind;
    private List<String> daysOfWeek;
    private LocalDate dueDate;
    private String reminderTime;
    private Boolean active;
    private LocalDate agreedOn;
}
