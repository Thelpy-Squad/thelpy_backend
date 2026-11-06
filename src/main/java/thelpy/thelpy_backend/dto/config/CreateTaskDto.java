package thelpy.thelpy_backend.dto.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import thelpy.thelpy_backend.entity.enums.TaskKind;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTaskDto {
    @NotBlank
    private String title;

    private String description;
    private String icon;

    @NotNull
    private TaskKind kind;

    private List<String> daysOfWeek;
    private LocalDate dueDate;
    private String reminderTime;
    private LocalDate agreedOn;
}
