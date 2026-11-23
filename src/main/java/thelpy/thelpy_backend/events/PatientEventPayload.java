package thelpy.thelpy_backend.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientEventPayload {
    private PatientEventType type;
    private UUID patientId;
    private Integer configVersion;
    private Instant occurredAt;
}
