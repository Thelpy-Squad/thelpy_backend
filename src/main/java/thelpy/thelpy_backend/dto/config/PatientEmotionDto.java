package thelpy.thelpy_backend.dto.config;

import com.fasterxml.jackson.annotation.JsonAlias;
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
    @JsonAlias("name")
    private String label;

    @NotNull
    private EmotionValence valence;

    private Integer sortOrder;
}
