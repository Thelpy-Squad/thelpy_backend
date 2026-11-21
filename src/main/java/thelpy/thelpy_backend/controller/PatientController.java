package thelpy.thelpy_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.dto.patient.PatientResponseDto;
import thelpy.thelpy_backend.dto.patient.PatientSummaryDto;
import thelpy.thelpy_backend.entity.PairingCode;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.repository.PairingCodeRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.PairingService;
import thelpy.thelpy_backend.service.PatientService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final PairingService pairingService;
    private final PatientRepository patientRepository;
    private final PairingCodeRepository pairingCodeRepository;

    // --- Web: Therapist Patient Management ---

    @GetMapping("/patients")
    public ResponseEntity<List<PatientSummaryDto>> getPatients(@AuthenticationPrincipal UserPrincipal principal) {
        List<PatientSummaryDto> patients = patientService.getPatientsForTherapist(principal.getId());
        return ResponseEntity.ok(patients);
    }

    @GetMapping("/patients/{id}")
    public ResponseEntity<PatientResponseDto> getPatientById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        PatientResponseDto patient = patientService.getPatientById(id, principal.getId());
        return ResponseEntity.ok(patient);
    }

    @PostMapping("/patients/draft")
    public ResponseEntity<PatientDraftDto> createDraft(@AuthenticationPrincipal UserPrincipal principal) {
        PatientDraftDto draft = patientService.createPatientDraft(principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(draft);
    }

    @PostMapping("/patients")
    public ResponseEntity<PatientDraftDto> confirmPatient(
            @Valid @RequestBody CreatePatientDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        PatientDraftDto draft = patientService.confirmNewPatient(dto, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(draft);
    }

    @PostMapping("/patients/{id}/end")
    public ResponseEntity<PatientResponseDto> endTherapy(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        PatientResponseDto response = patientService.endTherapy(id, principal.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/patients/{id}/pairing")
    public ResponseEntity<PatientDraftDto> getPairingCode(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Patient patient = patientRepository.findByIdAndTherapistId(id, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));

        PairingCode code = pairingCodeRepository.findFirstByPatientIdAndUsedAtIsNullOrderByCreatedAtDesc(id)
                .orElse(null);

        return ResponseEntity.ok(PatientDraftDto.builder()
                .patientId(patient.getId())
                .alias(patient.getAlias())
                .pairingCode(code != null ? code.getCode() : null)
                .pairingCodeExpiresAt(code != null ? code.getExpiresAt() : null)
                .build());
    }

    @PostMapping("/patients/{id}/pairing")
    public ResponseEntity<PatientDraftDto> regeneratePairingCode(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        patientRepository.findByIdAndTherapistId(id, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));

        PatientDraftDto draft = pairingService.regenerateCode(id);
        return ResponseEntity.ok(draft);
    }

    @DeleteMapping("/patients/{id}")
    public ResponseEntity<Void> deletePatientByTherapist(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        patientRepository.findByIdAndTherapistId(id, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));

        patientService.deletePatient(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/patient")
    public ResponseEntity<Void> deletePatient(@AuthenticationPrincipal UserPrincipal principal) {
        patientService.deletePatient(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
