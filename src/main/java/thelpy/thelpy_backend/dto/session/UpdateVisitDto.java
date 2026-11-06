package thelpy.thelpy_backend.dto.session;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.SessionStatus;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateVisitDto {
    private OffsetDateTime startsAt;
    private Integer durationMinutes;
    private SessionStatus status;
}
