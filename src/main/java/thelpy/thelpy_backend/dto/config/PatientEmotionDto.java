package thelpy.thelpy_backend.dto.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import thelpy.thelpy_backend.entity.enums.EmotionValence;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientEmotionDto {
    private UUID id;

    @NotBlank
    private String key;

    @NotBlank
    private String name;

    @NotNull
    private EmotionValence valence;

    private Integer sortOrder;
}
