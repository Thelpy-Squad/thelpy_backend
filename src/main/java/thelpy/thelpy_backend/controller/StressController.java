package thelpy.thelpy_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.stress.MomentStatsRequestDto;
import thelpy.thelpy_backend.dto.stress.StressAnalyticsDto;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.StressService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class StressController {

    private final StressService stressService;

    // --- Mobile: Upload Bucketed Stress Moment Stats ---

    @PutMapping("/patient/moment-stats/{weekStart}")
    public ResponseEntity<Void> putMomentStats(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @Valid @RequestBody MomentStatsRequestDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new IllegalArgumentException("weekStart must be a Monday.");
        }

        stressService.saveMomentStats(principal.getId(), weekStart, dto.getBuckets());
        return ResponseEntity.noContent().build();
    }

    // --- Web: Stress Analytics & Charts ---

    @GetMapping("/patients/{id}/stress")
    public ResponseEntity<StressAnalyticsDto> getStressAnalytics(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        StressAnalyticsDto analytics = stressService.getStressAnalytics(id, from, to);
        return ResponseEntity.ok(analytics);
    }
}
