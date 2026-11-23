package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.dto.patient.PatientResponseDto;
import thelpy.thelpy_backend.dto.patient.PatientSummaryDto;
import thelpy.thelpy_backend.entity.*;
import thelpy.thelpy_backend.entity.enums.EmotionValence;
import thelpy.thelpy_backend.entity.enums.PatientStatus;
import thelpy.thelpy_backend.events.PatientDomainEvent;
import thelpy.thelpy_backend.events.PatientEventType;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.exception.TherapyAlreadyEndedException;
import thelpy.thelpy_backend.mapper.PatientMapper;
import thelpy.thelpy_backend.repository.*;
import thelpy.thelpy_backend.service.helper.PairingCodeGenerator;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PatientService {

    private static final Duration PAIRING_CODE_VALIDITY = Duration.ofHours(24);

    private final PatientRepository patientRepository;
    private final TherapistRepository therapistRepository;
    private final PairingCodeRepository pairingCodeRepository;
    private final PatientConfigRepository patientConfigRepository;
    private final NoteSectionRepository noteSectionRepository;
    private final PatientEmotionRepository patientEmotionRepository;
    private final TaskCompletionRepository taskCompletionRepository;
    private final TaskRepository taskRepository;
    private final StressMomentRepository stressMomentRepository;
    private final TherapySessionRepository therapySessionRepository;
    private final TherapySessionSeriesRepository therapySessionSeriesRepository;
    private final PatientRefreshTokenRepository patientRefreshTokenRepository;

    private final PairingCodeGenerator pairingCodeGenerator;
    private final PatientMapper patientMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<PatientSummaryDto> getPatientsForTherapist(UUID therapistId) {
        if (!therapistRepository.existsById(therapistId)) {
            throw new ResourceNotFoundException("Therapist not found with id: " + therapistId);
        }

        return patientRepository.findByTherapistId(therapistId).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getDraft()))
                .map(patientMapper::toSummaryDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PatientResponseDto getPatientById(UUID patientId, UUID therapistId) {
        Patient patient = patientRepository.findByIdAndTherapistId(patientId, therapistId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId + " for therapist: " + therapistId));

        return patientMapper.toResponseDto(patient);
    }

    public PatientDraftDto createPatientDraft(UUID therapistId) {
        if (!therapistRepository.existsById(therapistId)) {
            throw new ResourceNotFoundException("Therapist not found with id: " + therapistId);
        }

        // Draft patient with placeholder alias
        Patient draftPatient = Patient.builder()
                .therapistId(therapistId)
                .alias("Nowy pacjent")
                .status(PatientStatus.PENDING)
                .draft(true)
                .therapyStartDate(LocalDate.now())
                .build();

        Patient saved = patientRepository.save(draftPatient);
        initializeDefaultPatientConfiguration(saved.getId());

        PairingCode pairingCode = generatePairingCodeEntity(saved.getId());

        return PatientDraftDto.builder()
                .patientId(saved.getId())
                .alias(saved.getAlias())
                .pairingCode(pairingCode.getCode())
                .pairingCodeExpiresAt(pairingCode.getExpiresAt())
                .build();
    }

    public PatientDraftDto confirmNewPatient(CreatePatientDto dto, UUID therapistId) {
        if (!therapistRepository.existsById(therapistId)) {
            throw new ResourceNotFoundException("Therapist not found with id: " + therapistId);
        }

        if (dto.getDraftId() != null) {
            Patient existingDraft = patientRepository.findByIdAndTherapistId(dto.getDraftId(), therapistId).orElse(null);
            if (existingDraft != null) {
                existingDraft.setAlias(dto.getAlias());
                existingDraft.setTherapyStartDate(
                        dto.getTherapyStartDate() != null ? dto.getTherapyStartDate() : LocalDate.now()
                );
                existingDraft.setDraft(false);
                if (existingDraft.getStatus() == null) {
                    existingDraft.setStatus(PatientStatus.PENDING);
                }
                Patient saved = patientRepository.save(existingDraft);
                initializeDefaultPatientConfiguration(saved.getId());

                PairingCode pairingCode = pairingCodeRepository
                        .findFirstByPatientIdAndUsedAtIsNullOrderByCreatedAtDesc(saved.getId())
                        .orElse(null);
                if (pairingCode == null && saved.getStatus() == PatientStatus.PENDING) {
                    pairingCode = generatePairingCodeEntity(saved.getId());
                }

                return PatientDraftDto.builder()
                        .patientId(saved.getId())
                        .alias(saved.getAlias())
                        .pairingCode(pairingCode != null ? pairingCode.getCode() : null)
                        .pairingCodeExpiresAt(pairingCode != null ? pairingCode.getExpiresAt() : null)
                        .build();
            }
        }

        Patient patient = Patient.builder()
                .therapistId(therapistId)
                .alias(dto.getAlias())
                .status(PatientStatus.PENDING)
                .draft(false)
                .therapyStartDate(dto.getTherapyStartDate() != null ? dto.getTherapyStartDate() : LocalDate.now())
                .build();

        Patient saved = patientRepository.save(patient);
        initializeDefaultPatientConfiguration(saved.getId());

        PairingCode pairingCode = generatePairingCodeEntity(saved.getId());

        return PatientDraftDto.builder()
                .patientId(saved.getId())
                .alias(saved.getAlias())
                .pairingCode(pairingCode.getCode())
                .pairingCodeExpiresAt(pairingCode.getExpiresAt())
                .build();
    }

    public PatientResponseDto endTherapy(UUID patientId, UUID therapistId) {
        Patient patient = patientRepository.findByIdAndTherapistId(patientId, therapistId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId + " for therapist: " + therapistId));

        if (patient.getStatus() == PatientStatus.ENDED) {
            throw new TherapyAlreadyEndedException("Therapy for patient " + patientId + " has already ended.");
        }

        patient.setStatus(PatientStatus.ENDED);
        patient.setEndedAt(Instant.now());
        Patient saved = patientRepository.save(patient);

        return patientMapper.toResponseDto(saved);
    }

    public void deletePatient(UUID patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        // GDPR hard delete: cascade across all child tables
        pairingCodeRepository.deleteByPatientId(patientId);
        patientRefreshTokenRepository.deleteByPatientId(patientId);
        patientConfigRepository.deleteByPatientId(patientId);
        noteSectionRepository.deleteByPatientId(patientId);
        patientEmotionRepository.deleteByPatientId(patientId);
        taskCompletionRepository.deleteByPatientId(patientId);
        taskRepository.deleteByPatientId(patientId);
        stressMomentRepository.deleteByPatientId(patientId);
        therapySessionRepository.deleteByPatientId(patientId);
        therapySessionSeriesRepository.deleteByPatientId(patientId);
        patientRepository.deleteById(patientId);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.PATIENT_DELETED, null));
    }

    public void initializeDefaultPatientConfiguration(UUID patientId) {
        // 1. PatientConfig
        if (patientConfigRepository.findByPatientId(patientId).isEmpty()) {
            PatientConfig config = PatientConfig.builder()
                    .patientId(patientId)
                    .version(1)
                    .widgetMoments(true)
                    .widgetWellbeingRating(true)
                    .widgetTasks(true)
                    .widgetNotes(true)
                    .learningPeriodDays(14)
                    .dailyPromptLimit(3)
                    .quietHoursStart("22:00")
                    .quietHoursEnd("07:00")
                    .build();
            patientConfigRepository.save(config);
        }

        // 2. Default Note Sections
        if (noteSectionRepository.findByPatientIdOrderBySortOrderAsc(patientId).isEmpty()) {
            List<NoteSection> defaultSections = List.of(
                    NoteSection.builder().patientId(patientId).id("week").title("Mój tydzień").kind("default").sortOrder(0).build(),
                    NoteSection.builder().patientId(patientId).id("feelings").title("Moje emocje i myśli").kind("default").sortOrder(1).build(),
                    NoteSection.builder().patientId(patientId).id("talk").title("O czym chcę porozmawiać").kind("default").sortOrder(2).build()
            );
            noteSectionRepository.saveAll(defaultSections);
        }

        // 3. Default Emotions
        if (patientEmotionRepository.findByPatientIdOrderBySortOrderAsc(patientId).isEmpty()) {
            List<PatientEmotion> defaultEmotions = List.of(
                    PatientEmotion.builder().patientId(patientId).key("calm").name("Spokój").valence(EmotionValence.POSITIVE).sortOrder(0).build(),
                    PatientEmotion.builder().patientId(patientId).key("joy").name("Radość").valence(EmotionValence.POSITIVE).sortOrder(1).build(),
                    PatientEmotion.builder().patientId(patientId).key("anxiety").name("Lęk / Niepokój").valence(EmotionValence.NEGATIVE).sortOrder(2).build(),
                    PatientEmotion.builder().patientId(patientId).key("sadness").name("Smutek").valence(EmotionValence.NEGATIVE).sortOrder(3).build(),
                    PatientEmotion.builder().patientId(patientId).key("anger").name("Złość").valence(EmotionValence.NEGATIVE).sortOrder(4).build(),
                    PatientEmotion.builder().patientId(patientId).key("fatigue").name("Zmęczenie").valence(EmotionValence.NEGATIVE).sortOrder(5).build()
            );
            patientEmotionRepository.saveAll(defaultEmotions);
        }
    }

    private PairingCode generatePairingCodeEntity(UUID patientId) {
        String code = pairingCodeGenerator.generateCode();
        PairingCode pairingCode = PairingCode.builder()
                .patientId(patientId)
                .code(code)
                .expiresAt(Instant.now().plus(PAIRING_CODE_VALIDITY))
                .build();
        return pairingCodeRepository.save(pairingCode);
    }
}
