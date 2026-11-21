package thelpy.thelpy_backend.dto.session;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.SessionStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpcomingSessionDto {
    private UUID id;
    private OffsetDateTime scheduledAt;
    private Integer durationMinutes;
    private SessionStatus status;
}
