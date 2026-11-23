package thelpy.thelpy_backend.events;

import java.util.UUID;

public record PatientDomainEvent(
        UUID patientId,
        PatientEventType type,
        Integer configVersion
) {
}
