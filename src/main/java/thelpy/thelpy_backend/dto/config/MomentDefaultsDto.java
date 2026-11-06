package thelpy.thelpy_backend.dto.config;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MomentDefaultsDto {
    private Integer dailyPromptLimit;
    private String quietHoursStart;
    private String quietHoursEnd;
}
