package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.session.*;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.PatientConfig;
import thelpy.thelpy_backend.entity.TherapySession;
import thelpy.thelpy_backend.entity.TherapySessionSeries;
import thelpy.thelpy_backend.entity.enums.SessionStatus;
import thelpy.thelpy_backend.events.PatientDomainEvent;
import thelpy.thelpy_backend.events.PatientEventType;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.mapper.SessionMapper;
import thelpy.thelpy_backend.repository.PatientConfigRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.repository.TherapySessionRepository;
import thelpy.thelpy_backend.repository.TherapySessionSeriesRepository;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class SessionService {

    private static final ZoneId APP_ZONE = ZoneId.of("Europe/Warsaw");

    private final TherapySessionRepository therapySessionRepository;
    private final TherapySessionSeriesRepository therapySessionSeriesRepository;
    private final PatientRepository patientRepository;
    private final PatientConfigRepository patientConfigRepository;
    private final SessionMapper sessionMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<CalendarVisitDto> getVisitsForCalendar(UUID therapistId, LocalDate from, LocalDate to) {
        OffsetDateTime fromDateTime = from.atStartOfDay(APP_ZONE).toOffsetDateTime();
        OffsetDateTime toDateTime = to.atTime(LocalTime.MAX).atZone(APP_ZONE).toOffsetDateTime();

        List<TherapySession> sessions = therapySessionRepository
                .findByTherapistIdAndStartsAtBetweenOrderByStartsAtAsc(therapistId, fromDateTime, toDateTime);

        // Preload patient aliases
        Set<UUID> patientIds = sessions.stream().map(TherapySession::getPatientId).collect(Collectors.toSet());
        Map<UUID, String> aliasMap = patientRepository.findAllById(patientIds).stream()
                .collect(Collectors.toMap(Patient::getId, Patient::getAlias));

        return sessions.stream()
                .map(s -> sessionMapper.toCalendarVisitDto(s, aliasMap.get(s.getPatientId())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UpcomingSessionDto> getUpcomingSessions(UUID patientId, int limit) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        OffsetDateTime now = OffsetDateTime.now(APP_ZONE);
        List<TherapySession> sessions = therapySessionRepository
                .findByPatientIdAndStatusAndStartsAtAfterOrderByStartsAtAsc(patientId, SessionStatus.SCHEDULED, now);

        return sessions.stream()
                .limit(limit > 0 ? limit : 5)
                .map(sessionMapper::toUpcomingSessionDto)
                .collect(Collectors.toList());
    }

    public CalendarVisitDto createSingleVisit(CreateVisitDto dto, UUID therapistId) {
        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + dto.getPatientId()));

        TherapySession session = TherapySession.builder()
                .patientId(dto.getPatientId())
                .therapistId(therapistId)
                .startsAt(dto.getStartsAt())
                .durationMinutes(dto.getDurationMinutes() != null ? dto.getDurationMinutes() : 50)
                .status(SessionStatus.SCHEDULED)
                .build();

        TherapySession saved = therapySessionRepository.save(session);
        publishSessionsUpdated(dto.getPatientId());
        return sessionMapper.toCalendarVisitDto(saved, patient.getAlias());
    }

    public List<CalendarVisitDto> createRecurringSeries(CreateSeriesDto dto, UUID therapistId) {
        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + dto.getPatientId()));

        int interval = dto.getIntervalWeeks() != null && dto.getIntervalWeeks() > 0 ? dto.getIntervalWeeks() : 1;
        int count = dto.getNumberOfSessions() != null && dto.getNumberOfSessions() > 0 ? dto.getNumberOfSessions() : 12;
        int duration = dto.getDurationMinutes() != null ? dto.getDurationMinutes() : 50;

        LocalTime time = LocalTime.parse(dto.getStartTime());

        TherapySessionSeries series = TherapySessionSeries.builder()
                .patientId(dto.getPatientId())
                .therapistId(therapistId)
                .startDate(dto.getStartDate())
                .startTime(dto.getStartTime())
                .durationMinutes(duration)
                .intervalWeeks(interval)
                .build();

        TherapySessionSeries savedSeries = therapySessionSeriesRepository.save(series);

        List<TherapySession> sessions = new ArrayList<>();
        LocalDate currentDate = dto.getStartDate();
        for (int i = 0; i < count; i++) {
            OffsetDateTime sessionStart = currentDate.atTime(time).atZone(APP_ZONE).toOffsetDateTime();
            sessions.add(TherapySession.builder()
                    .patientId(dto.getPatientId())
                    .therapistId(therapistId)
                    .seriesId(savedSeries.getId())
                    .startsAt(sessionStart)
                    .durationMinutes(duration)
                    .status(SessionStatus.SCHEDULED)
                    .build());

            currentDate = currentDate.plusWeeks(interval);
        }

        List<TherapySession> savedSessions = therapySessionRepository.saveAll(sessions);
        publishSessionsUpdated(dto.getPatientId());

        return savedSessions.stream()
                .map(s -> sessionMapper.toCalendarVisitDto(s, patient.getAlias()))
                .collect(Collectors.toList());
    }

    public CalendarVisitDto updateVisit(UUID visitId, UpdateVisitDto dto) {
        TherapySession session = therapySessionRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Therapy visit not found with id: " + visitId));

        if (dto.getStartsAt() != null) session.setStartsAt(dto.getStartsAt());
        if (dto.getDurationMinutes() != null) session.setDurationMinutes(dto.getDurationMinutes());
        if (dto.getStatus() != null) session.setStatus(dto.getStatus());

        TherapySession saved = therapySessionRepository.save(session);
        publishSessionsUpdated(saved.getPatientId());
        String alias = patientRepository.findById(saved.getPatientId()).map(Patient::getAlias).orElse(null);
        return sessionMapper.toCalendarVisitDto(saved, alias);
    }

    public CalendarVisitDto cancelVisit(UUID visitId) {
        TherapySession session = therapySessionRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Therapy visit not found with id: " + visitId));

        session.setStatus(SessionStatus.CANCELLED);
        TherapySession saved = therapySessionRepository.save(session);
        publishSessionsUpdated(saved.getPatientId());
        String alias = patientRepository.findById(saved.getPatientId()).map(Patient::getAlias).orElse(null);
        return sessionMapper.toCalendarVisitDto(saved, alias);
    }

    public void deleteSeries(UUID seriesId) {
        TherapySessionSeries series = therapySessionSeriesRepository.findById(seriesId)
                .orElseThrow(() -> new ResourceNotFoundException("Therapy session series not found with id: " + seriesId));
        UUID patientId = series.getPatientId();
        therapySessionRepository.deleteBySeriesId(seriesId);
        therapySessionSeriesRepository.deleteById(seriesId);
        publishSessionsUpdated(patientId);
    }

    private void publishSessionsUpdated(UUID patientId) {
        Integer configVersion = patientConfigRepository.findByPatientId(patientId)
                .map(PatientConfig::getVersion)
                .orElse(null);
        eventPublisher.publishEvent(new PatientDomainEvent(patientId, PatientEventType.SESSIONS_UPDATED, configVersion));
    }
}
