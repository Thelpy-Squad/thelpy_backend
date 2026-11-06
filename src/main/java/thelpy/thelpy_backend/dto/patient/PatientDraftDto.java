package thelpy.thelpy_backend.dto.patient;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientDraftDto {
    private UUID patientId;
    private String alias;
    private String pairingCode;
    private Instant pairingCodeExpiresAt;
}
