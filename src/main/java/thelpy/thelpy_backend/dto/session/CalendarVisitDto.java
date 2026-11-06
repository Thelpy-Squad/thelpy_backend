package thelpy.thelpy_backend.dto.session;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.SessionStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalendarVisitDto {
    private UUID id;
    private UUID patientId;
    private String patientAlias;
    private UUID therapistId;
    private UUID seriesId;
    private OffsetDateTime startsAt;
    private Integer durationMinutes;
    private SessionStatus status;
}
