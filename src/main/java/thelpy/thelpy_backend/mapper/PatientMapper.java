package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.patient.PatientResponseDto;
import thelpy.thelpy_backend.dto.patient.PatientSummaryDto;
import thelpy.thelpy_backend.entity.Patient;

@Component
public class PatientMapper {

    public PatientSummaryDto toSummaryDto(Patient patient) {
        if (patient == null) return null;
        return PatientSummaryDto.builder()
                .id(patient.getId())
                .alias(patient.getAlias())
                .status(patient.getStatus())
                .therapyStartDate(patient.getTherapyStartDate())
                .appLinkedAt(patient.getAppLinkedAt())
                .endedAt(patient.getEndedAt())
                .createdAt(patient.getCreatedAt())
                .build();
    }

    public PatientResponseDto toResponseDto(Patient patient) {
        if (patient == null) return null;
        return PatientResponseDto.builder()
                .id(patient.getId())
                .therapistId(patient.getTherapistId())
                .alias(patient.getAlias())
                .status(patient.getStatus())
                .therapyStartDate(patient.getTherapyStartDate())
                .appLinkedAt(patient.getAppLinkedAt())
                .endedAt(patient.getEndedAt())
                .createdAt(patient.getCreatedAt())
                .updatedAt(patient.getUpdatedAt())
                .build();
    }
}
