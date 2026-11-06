package thelpy.thelpy_backend.dto.session;

import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpcomingSessionDto {
    private UUID id;
    private OffsetDateTime startsAt;
    private Integer durationMinutes;
}
