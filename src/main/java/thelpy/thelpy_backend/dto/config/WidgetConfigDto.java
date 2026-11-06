package thelpy.thelpy_backend.dto.config;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WidgetConfigDto {
    private String type;
    private Boolean enabled;
}
