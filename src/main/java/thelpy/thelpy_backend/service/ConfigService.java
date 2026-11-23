package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.config.*;
import thelpy.thelpy_backend.entity.*;
import thelpy.thelpy_backend.events.PatientDomainEvent;
import thelpy.thelpy_backend.events.PatientEventType;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.mapper.ConfigMapper;
import thelpy.thelpy_backend.mapper.HelplineMapper;
import thelpy.thelpy_backend.mapper.SessionMapper;
import thelpy.thelpy_backend.repository.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ConfigService {

    private final PatientConfigRepository patientConfigRepository;
    private final NoteSectionRepository noteSectionRepository;
    private final PatientEmotionRepository patientEmotionRepository;
    private final TaskRepository taskRepository;
    private final PatientRepository patientRepository;
    private final TherapistRepository therapistRepository;
    private final ConfigMapper configMapper;

    private final HelplineRepository helplineRepository;
    private final TherapySessionRepository therapySessionRepository;
    private final HelplineMapper helplineMapper;
    private final SessionMapper sessionMapper;
    private final ApplicationEventPublisher eventPublisher;

    // --- 1. General Config & Widgets (/config) ---

    @Transactional(readOnly = true)
    public MobilePatientConfigDto getFullConfigForMobile(UUID patientId) {
        PatientConfig config = getPatientConfigEntity(patientId);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId));
        Therapist therapist = therapistRepository.findById(patient.getTherapistId()).orElse(null);

        List<NoteSectionDto> noteSections = getNoteSections(patientId);
        List<thelpy.thelpy_backend.dto.helpline.HelplineDto> helplines = helplineRepository.findAllByOrderBySortOrderAsc().stream()
                .map(helplineMapper::toDto)
                .collect(Collectors.toList());

        java.time.OffsetDateTime now = java.time.OffsetDateTime.now(java.time.ZoneId.of("Europe/Warsaw"));
        List<thelpy.thelpy_backend.dto.session.UpcomingSessionDto> sessions = therapySessionRepository
                .findByPatientIdAndStatusAndStartsAtAfterOrderByStartsAtAsc(patientId, thelpy.thelpy_backend.entity.enums.SessionStatus.SCHEDULED, now).stream()
                .limit(5)
                .map(sessionMapper::toUpcomingSessionDto)
                .collect(Collectors.toList());

        return configMapper.toMobilePatientConfigDto(config, patient, therapist, noteSections, helplines, sessions);
    }

    @Transactional(readOnly = true)
    public GeneralConfigDto getGeneralConfig(UUID patientId) {
        PatientConfig config = getPatientConfigEntity(patientId);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId));
        Therapist therapist = therapistRepository.findById(patient.getTherapistId()).orElse(null);

        return configMapper.toGeneralConfigDto(config, patient, therapist);
    }

    public GeneralConfigDto updateGeneralConfig(UUID patientId, UpdateGeneralConfigDto dto) {
        PatientConfig config = getPatientConfigEntity(patientId);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + patientId));
        Therapist therapist = therapistRepository.findById(patient.getTherapistId()).orElse(null);

        if (dto.getWidgetMoments() != null) config.setWidgetMoments(dto.getWidgetMoments());
        if (dto.getWidgetWellbeingRating() != null) config.setWidgetWellbeingRating(dto.getWidgetWellbeingRating());
        if (dto.getWidgetTasks() != null) config.setWidgetTasks(dto.getWidgetTasks());
        if (dto.getWidgetNotes() != null) config.setWidgetNotes(dto.getWidgetNotes());
        if (dto.getLearningPeriodDays() != null) config.setLearningPeriodDays(dto.getLearningPeriodDays());
        if (dto.getDailyPromptLimit() != null) config.setDailyPromptLimit(dto.getDailyPromptLimit());
        if (dto.getQuietHoursStart() != null) config.setQuietHoursStart(dto.getQuietHoursStart());
        if (dto.getQuietHoursEnd() != null) config.setQuietHoursEnd(dto.getQuietHoursEnd());

        bumpVersion(config);
        PatientConfig saved = patientConfigRepository.save(config);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.CONFIG_UPDATED, saved.getVersion()));
        return configMapper.toGeneralConfigDto(saved, patient, therapist);
    }

    // --- 2. Note Sections (/config/notes) ---

    @Transactional(readOnly = true)
    public List<NoteSectionDto> getNoteSections(UUID patientId) {
        ensurePatientExists(patientId);
        return noteSectionRepository.findByPatientIdOrderBySortOrderAsc(patientId).stream()
                .map(configMapper::toNoteSectionDto)
                .collect(Collectors.toList());
    }

    public List<NoteSectionDto> updateNoteSections(UUID patientId, List<NoteSectionDto> sections) {
        ensurePatientExists(patientId);

        noteSectionRepository.deleteByPatientId(patientId);

        AtomicInteger sortOrderCounter = new AtomicInteger(0);
        List<NoteSection> entities = sections.stream()
                .map(dto -> {
                    NoteSection entity = configMapper.toNoteSectionEntity(patientId, dto);
                    if (entity.getSortOrder() == null || entity.getSortOrder() == 0) {
                        entity.setSortOrder(sortOrderCounter.getAndIncrement());
                    }
                    return entity;
                })
                .collect(Collectors.toList());

        List<NoteSection> saved = noteSectionRepository.saveAll(entities);
        Integer version = bumpPatientVersion(patientId);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.CONFIG_UPDATED, version));

        return saved.stream()
                .map(configMapper::toNoteSectionDto)
                .collect(Collectors.toList());
    }

    // --- 3. Patient Emotions (/config/emotions) ---

    @Transactional(readOnly = true)
    public List<PatientEmotionDto> getPatientEmotions(UUID patientId) {
        ensurePatientExists(patientId);
        return patientEmotionRepository.findByPatientIdOrderBySortOrderAsc(patientId).stream()
                .map(configMapper::toEmotionDto)
                .collect(Collectors.toList());
    }

    public List<PatientEmotionDto> updatePatientEmotions(UUID patientId, List<PatientEmotionDto> emotions) {
        ensurePatientExists(patientId);

        patientEmotionRepository.deleteByPatientId(patientId);

        AtomicInteger sortOrderCounter = new AtomicInteger(0);
        List<PatientEmotion> entities = emotions.stream()
                .map(dto -> {
                    PatientEmotion entity = configMapper.toEmotionEntity(patientId, dto);
                    entity.setId(null); // allow generating new UUIDs
                    if (entity.getSortOrder() == null || entity.getSortOrder() == 0) {
                        entity.setSortOrder(sortOrderCounter.getAndIncrement());
                    }
                    return entity;
                })
                .collect(Collectors.toList());

        List<PatientEmotion> saved = patientEmotionRepository.saveAll(entities);
        Integer version = bumpPatientVersion(patientId);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.CONFIG_UPDATED, version));

        return saved.stream()
                .map(configMapper::toEmotionDto)
                .collect(Collectors.toList());
    }

    // --- 4. Task Configuration (/config/tasks) ---

    @Transactional(readOnly = true)
    public List<TaskDefinitionDto> getTaskDefinitions(UUID patientId, Boolean activeOnly) {
        ensurePatientExists(patientId);
        List<Task> tasks;
        if (Boolean.TRUE.equals(activeOnly)) {
            tasks = taskRepository.findByPatientIdAndActive(patientId, true);
        } else {
            tasks = taskRepository.findByPatientId(patientId);
        }

        return tasks.stream()
                .map(configMapper::toTaskDefinitionDto)
                .collect(Collectors.toList());
    }

    public TaskDefinitionDto createTask(UUID patientId, CreateTaskDto dto) {
        ensurePatientExists(patientId);
        Task entity = configMapper.toTaskEntity(patientId, dto);
        Task saved = taskRepository.save(entity);

        Integer version = bumpPatientVersion(patientId);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.TASKS_UPDATED, version));
        return configMapper.toTaskDefinitionDto(saved);
    }

    public TaskDefinitionDto updateTask(UUID taskId, UpdateTaskDto dto) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        if (dto.getTitle() != null) task.setTitle(dto.getTitle());
        if (dto.getDescription() != null) task.setDescription(dto.getDescription());
        if (dto.getIcon() != null) task.setIcon(dto.getIcon());
        if (dto.getKind() != null) task.setKind(dto.getKind());
        if (dto.getDaysOfWeek() != null) task.setDaysOfWeek(ConfigMapper.formatDaysOfWeek(dto.getDaysOfWeek()));
        if (dto.getDueDate() != null) task.setDueDate(dto.getDueDate());
        if (dto.getReminderTime() != null) task.setReminderTime(dto.getReminderTime());
        if (dto.getActive() != null) task.setActive(dto.getActive());

        Task saved = taskRepository.save(task);
        Integer version = bumpPatientVersion(task.getPatientId());
        eventPublisher.publishEvent(new PatientDomainEvent(task.getPatientId(), PatientEventType.TASKS_UPDATED, version));

        return configMapper.toTaskDefinitionDto(saved);
    }

    public TaskDefinitionDto archiveOrRestoreTask(UUID taskId, boolean active) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));

        task.setActive(active);
        Task saved = taskRepository.save(task);
        Integer version = bumpPatientVersion(task.getPatientId());
        eventPublisher.publishEvent(new PatientDomainEvent(task.getPatientId(), PatientEventType.TASKS_UPDATED, version));

        return configMapper.toTaskDefinitionDto(saved);
    }

    // --- Internal Version Bumping ---

    private Integer bumpPatientVersion(UUID patientId) {
        PatientConfig config = getPatientConfigEntity(patientId);
        bumpVersion(config);
        return patientConfigRepository.save(config).getVersion();
    }

    private void bumpVersion(PatientConfig config) {
        config.setVersion(config.getVersion() != null ? config.getVersion() + 1 : 1);
    }

    private PatientConfig getPatientConfigEntity(UUID patientId) {
        return patientConfigRepository.findByPatientId(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient configuration not found for patient id: " + patientId));
    }

    private void ensurePatientExists(UUID patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }
    }
}
