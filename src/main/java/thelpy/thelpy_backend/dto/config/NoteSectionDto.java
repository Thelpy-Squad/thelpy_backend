package thelpy.thelpy_backend.dto.config;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoteSectionDto {
    @NotBlank
    private String key;

    @NotBlank
    private String title;

    private String kind;
    private String icon;
    private Integer sortOrder;
    private Boolean custom;
}
