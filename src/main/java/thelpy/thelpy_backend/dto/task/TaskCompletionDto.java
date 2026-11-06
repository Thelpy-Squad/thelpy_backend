package thelpy.thelpy_backend.dto.task;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskCompletionDto {
    private UUID id;
    private UUID taskId;
    private UUID patientId;

    @NotNull
    private LocalDate completionDate;

    private Instant completedAt;
    private String note;
}
