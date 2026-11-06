package thelpy.thelpy_backend.dto.config;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateGeneralConfigDto {
    private Boolean widgetMoments;
    private Boolean widgetWellbeingRating;
    private Boolean widgetHomework;
    private Boolean widgetNotes;
    private Integer learningPeriodDays;
    private Integer dailyPromptLimit;
    private String quietHoursStart;
    private String quietHoursEnd;
}
