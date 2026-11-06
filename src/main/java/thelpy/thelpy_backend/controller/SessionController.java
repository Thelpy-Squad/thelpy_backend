package thelpy.thelpy_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.session.*;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.SessionService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    // =========================================================================
    // 1. Web: Therapist Calendar & Visit Scheduling
    // =========================================================================

    @GetMapping("/visits")
    public ResponseEntity<List<CalendarVisitDto>> getVisitsForCalendar(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        if (from == null) from = YearMonth.now().atDay(1);
        if (to == null) to = YearMonth.now().atEndOfMonth();

        List<CalendarVisitDto> visits = sessionService.getVisitsForCalendar(principal.getId(), from, to);
        return ResponseEntity.ok(visits);
    }

    @PostMapping("/visits")
    public ResponseEntity<CalendarVisitDto> createVisit(
            @Valid @RequestBody CreateVisitDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        CalendarVisitDto visit = sessionService.createSingleVisit(dto, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(visit);
    }

    @PostMapping("/visits/series")
    public ResponseEntity<List<CalendarVisitDto>> createSeries(
            @Valid @RequestBody CreateSeriesDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<CalendarVisitDto> visits = sessionService.createRecurringSeries(dto, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(visits);
    }

    @PutMapping("/visits/{id}")
    public ResponseEntity<CalendarVisitDto> updateVisit(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVisitDto dto
    ) {
        CalendarVisitDto updated = sessionService.updateVisit(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/visits/{id}")
    public ResponseEntity<CalendarVisitDto> cancelVisit(@PathVariable UUID id) {
        CalendarVisitDto cancelled = sessionService.cancelVisit(id);
        return ResponseEntity.ok(cancelled);
    }

    @DeleteMapping("/visits/series/{seriesId}")
    public ResponseEntity<Void> deleteSeries(@PathVariable UUID seriesId) {
        sessionService.deleteSeries(seriesId);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // 2. Upcoming Sessions (Mobile & Web)
    // =========================================================================

    @GetMapping("/patient/sessions/upcoming")
    public ResponseEntity<List<UpcomingSessionDto>> getPatientUpcomingSessions(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "5") int limit
    ) {
        List<UpcomingSessionDto> upcoming = sessionService.getUpcomingSessions(principal.getId(), limit);
        return ResponseEntity.ok(upcoming);
    }

    @GetMapping("/patients/{id}/sessions/upcoming")
    public ResponseEntity<List<UpcomingSessionDto>> getTherapistUpcomingSessions(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "5") int limit
    ) {
        List<UpcomingSessionDto> upcoming = sessionService.getUpcomingSessions(id, limit);
        return ResponseEntity.ok(upcoming);
    }
}
