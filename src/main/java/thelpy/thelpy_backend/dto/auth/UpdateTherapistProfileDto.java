package thelpy.thelpy_backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateTherapistProfileDto {
    @NotBlank
    private String name;

    @NotBlank
    private String surname;

    private String title;
}
