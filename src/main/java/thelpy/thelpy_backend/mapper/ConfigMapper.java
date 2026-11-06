package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.config.*;
import thelpy.thelpy_backend.entity.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ConfigMapper {

    public MobilePatientConfigDto toMobilePatientConfigDto(
            PatientConfig config,
            Patient patient,
            Therapist therapist,
            List<NoteSectionDto> noteSections,
            List<thelpy.thelpy_backend.dto.helpline.HelplineDto> helplines,
            List<thelpy.thelpy_backend.dto.session.UpcomingSessionDto> sessions
    ) {
        if (config == null) return null;
        String therapistName = null;
        if (therapist != null) {
            therapistName = therapist.getTitle() != null && !therapist.getTitle().isBlank()
                    ? therapist.getTitle() + " " + therapist.getName() + " " + therapist.getSurname()
                    : therapist.getName() + " " + therapist.getSurname();
        }

        List<WidgetConfigDto> widgets = List.of(
                WidgetConfigDto.builder().type("MOMENTS").enabled(Boolean.TRUE.equals(config.getWidgetMoments())).build(),
                WidgetConfigDto.builder().type("WELLBEING_RATING").enabled(Boolean.TRUE.equals(config.getWidgetWellbeingRating())).build(),
                WidgetConfigDto.builder().type("HOMEWORK").enabled(Boolean.TRUE.equals(config.getWidgetHomework())).build(),
                WidgetConfigDto.builder().type("NOTES").enabled(Boolean.TRUE.equals(config.getWidgetNotes())).build()
        );

        MomentDefaultsDto momentDefaults = MomentDefaultsDto.builder()
                .dailyPromptLimit(config.getDailyPromptLimit())
                .quietHoursStart(config.getQuietHoursStart())
                .quietHoursEnd(config.getQuietHoursEnd())
                .build();

        thelpy.thelpy_backend.dto.auth.TherapistProfileDto therapistDto = null;
        if (therapist != null) {
            therapistDto = thelpy.thelpy_backend.dto.auth.TherapistProfileDto.builder()
                    .id(therapist.getId())
                    .email(therapist.getEmail())
                    .name(therapist.getName())
                    .surname(therapist.getSurname())
                    .title(therapist.getTitle())
                    .displayName(therapistName)
                    .build();
        }

        return MobilePatientConfigDto.builder()
                .version(config.getVersion())
                .alias(patient != null ? patient.getAlias() : null)
                .therapist(therapistDto)
                .therapyStatus(patient != null ? patient.getStatus() : null)
                .widgets(widgets)
                .sessions(sessions)
                .noteSections(noteSections)
                .helplines(helplines)
                .learningPeriodDays(config.getLearningPeriodDays())
                .momentDefaults(momentDefaults)
                .build();
    }

    public GeneralConfigDto toGeneralConfigDto(PatientConfig config, Patient patient, Therapist therapist) {
        if (config == null) return null;
        String therapistName = null;
        if (therapist != null) {
            therapistName = therapist.getTitle() != null && !therapist.getTitle().isBlank()
                    ? therapist.getTitle() + " " + therapist.getName() + " " + therapist.getSurname()
                    : therapist.getName() + " " + therapist.getSurname();
        }

        return GeneralConfigDto.builder()
                .patientId(config.getPatientId())
                .version(config.getVersion())
                .alias(patient != null ? patient.getAlias() : null)
                .therapyStatus(patient != null ? patient.getStatus() : null)
                .therapistDisplayName(therapistName)
                .widgetMoments(config.getWidgetMoments())
                .widgetWellbeingRating(config.getWidgetWellbeingRating())
                .widgetHomework(config.getWidgetHomework())
                .widgetNotes(config.getWidgetNotes())
                .learningPeriodDays(config.getLearningPeriodDays())
                .dailyPromptLimit(config.getDailyPromptLimit())
                .quietHoursStart(config.getQuietHoursStart())
                .quietHoursEnd(config.getQuietHoursEnd())
                .build();
    }

    public NoteSectionDto toNoteSectionDto(NoteSection entity) {
        if (entity == null) return null;
        return NoteSectionDto.builder()
                .key(entity.getId())
                .title(entity.getTitle())
                .kind(entity.getKind())
                .icon(entity.getIcon())
                .sortOrder(entity.getSortOrder())
                .custom("custom".equalsIgnoreCase(entity.getKind()))
                .build();
    }

    public NoteSection toNoteSectionEntity(UUID patientId, NoteSectionDto dto) {
        if (dto == null) return null;
        String kind = dto.getKind();
        if (kind == null) {
            kind = Boolean.TRUE.equals(dto.getCustom()) ? "custom" : "default";
        }
        return NoteSection.builder()
                .patientId(patientId)
                .id(dto.getKey())
                .title(dto.getTitle())
                .kind(kind)
                .icon(dto.getIcon())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .build();
    }

    public PatientEmotionDto toEmotionDto(PatientEmotion entity) {
        if (entity == null) return null;
        return PatientEmotionDto.builder()
                .id(entity.getId())
                .key(entity.getKey())
                .name(entity.getName())
                .valence(entity.getValence())
                .sortOrder(entity.getSortOrder())
                .build();
    }

    public PatientEmotion toEmotionEntity(UUID patientId, PatientEmotionDto dto) {
        if (dto == null) return null;
        return PatientEmotion.builder()
                .id(dto.getId())
                .patientId(patientId)
                .key(dto.getKey())
                .name(dto.getName())
                .valence(dto.getValence())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .build();
    }

    public TaskDefinitionDto toTaskDefinitionDto(HomeworkTask entity) {
        if (entity == null) return null;
        List<String> days = parseDaysOfWeek(entity.getDaysOfWeek());
        return TaskDefinitionDto.builder()
                .id(entity.getId())
                .patientId(entity.getPatientId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .icon(entity.getIcon())
                .kind(entity.getKind())
                .daysOfWeek(days)
                .dueDate(entity.getDueDate())
                .reminderTime(entity.getReminderTime())
                .active(entity.getActive())
                .agreedOn(entity.getAgreedOn())
                .build();
    }

    public HomeworkTask toTaskEntity(UUID patientId, CreateTaskDto dto) {
        if (dto == null) return null;
        return HomeworkTask.builder()
                .patientId(patientId)
                .title(dto.getTitle())
                .description(dto.getDescription())
                .icon(dto.getIcon())
                .kind(dto.getKind())
                .daysOfWeek(formatDaysOfWeek(dto.getDaysOfWeek()))
                .dueDate(dto.getDueDate())
                .reminderTime(dto.getReminderTime())
                .active(true)
                .agreedOn(dto.getAgreedOn() != null ? dto.getAgreedOn() : java.time.LocalDate.now())
                .build();
    }

    public static List<String> parseDaysOfWeek(String daysOfWeek) {
        if (daysOfWeek == null || daysOfWeek.isBlank()) return Collections.emptyList();
        return Arrays.stream(daysOfWeek.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    public static String formatDaysOfWeek(List<String> daysOfWeek) {
        if (daysOfWeek == null || daysOfWeek.isEmpty()) return null;
        return String.join(",", daysOfWeek);
    }
}
