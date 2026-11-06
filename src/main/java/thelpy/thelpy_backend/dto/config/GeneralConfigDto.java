package thelpy.thelpy_backend.dto.config;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.PatientStatus;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeneralConfigDto {
    private UUID patientId;
    private Integer version;
    private String alias;
    private PatientStatus therapyStatus;
    private String therapistDisplayName;
    private Boolean widgetMoments;
    private Boolean widgetWellbeingRating;
    private Boolean widgetHomework;
    private Boolean widgetNotes;
    private Integer learningPeriodDays;
    private Integer dailyPromptLimit;
    private String quietHoursStart;
    private String quietHoursEnd;
}
