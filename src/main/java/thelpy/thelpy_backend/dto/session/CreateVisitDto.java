package thelpy.thelpy_backend.dto.session;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateVisitDto {
    @NotNull
    private UUID patientId;

    @NotNull
    private OffsetDateTime startsAt;

    @Builder.Default
    private Integer durationMinutes = 50;
}
