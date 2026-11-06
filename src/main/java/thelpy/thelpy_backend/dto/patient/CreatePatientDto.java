package thelpy.thelpy_backend.dto.patient;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePatientDto {
    @NotBlank
    private String alias;

    private LocalDate therapyStartDate;
}
