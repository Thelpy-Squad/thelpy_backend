package thelpy.thelpy_backend.dto.patient;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.PatientStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientSummaryDto {
    private UUID id;
    private String alias;
    private PatientStatus status;
    private LocalDate therapyStartDate;
    private Instant appLinkedAt;
    private Instant endedAt;
    private Instant createdAt;
}
