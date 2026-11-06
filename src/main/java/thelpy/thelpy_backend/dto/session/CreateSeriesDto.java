package thelpy.thelpy_backend.dto.session;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateSeriesDto {
    @NotNull
    private UUID patientId;

    @NotNull
    private LocalDate startDate;

    @NotBlank
    private String startTime;

    @Builder.Default
    private Integer durationMinutes = 50;

    @Builder.Default
    @Min(1)
    private Integer intervalWeeks = 1;

    @Builder.Default
    @Min(1)
    private Integer numberOfSessions = 12;
}
