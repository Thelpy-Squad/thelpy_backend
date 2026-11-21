package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.session.CalendarVisitDto;
import thelpy.thelpy_backend.dto.session.UpcomingSessionDto;
import thelpy.thelpy_backend.entity.TherapySession;
import thelpy.thelpy_backend.entity.enums.SessionStatus;

@Component
public class SessionMapper {

    public CalendarVisitDto toCalendarVisitDto(TherapySession entity, String patientAlias) {
        if (entity == null) return null;
        return CalendarVisitDto.builder()
                .id(entity.getId())
                .patientId(entity.getPatientId())
                .patientAlias(patientAlias)
                .therapistId(entity.getTherapistId())
                .seriesId(entity.getSeriesId())
                .startsAt(entity.getStartsAt())
                .durationMinutes(entity.getDurationMinutes())
                .status(entity.getStatus())
                .build();
    }

    public UpcomingSessionDto toUpcomingSessionDto(TherapySession entity) {
        if (entity == null) return null;
        return UpcomingSessionDto.builder()
                .id(entity.getId())
                .scheduledAt(entity.getStartsAt())
                .durationMinutes(entity.getDurationMinutes())
                .status(entity.getStatus() != null ? entity.getStatus() : SessionStatus.SCHEDULED)
                .build();
    }
}
