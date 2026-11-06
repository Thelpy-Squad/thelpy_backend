package thelpy.thelpy_backend.dto.config;

import lombok.*;
import thelpy.thelpy_backend.dto.auth.TherapistProfileDto;
import thelpy.thelpy_backend.dto.helpline.HelplineDto;
import thelpy.thelpy_backend.dto.session.UpcomingSessionDto;
import thelpy.thelpy_backend.entity.enums.PatientStatus;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MobilePatientConfigDto {
    private Integer version;
    private String alias;
    private TherapistProfileDto therapist;
    private PatientStatus therapyStatus;
    private List<WidgetConfigDto> widgets;
    private List<UpcomingSessionDto> sessions;
    private List<NoteSectionDto> noteSections;
    private List<HelplineDto> helplines;
    private Integer learningPeriodDays;
    private MomentDefaultsDto momentDefaults;
}
