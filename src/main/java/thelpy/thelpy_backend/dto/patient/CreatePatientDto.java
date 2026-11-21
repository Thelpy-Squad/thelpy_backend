package thelpy.thelpy_backend.dto.patient;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePatientDto {
    private UUID draftId;

    @NotBlank
    private String alias;

    private LocalDate therapyStartDate;
}
