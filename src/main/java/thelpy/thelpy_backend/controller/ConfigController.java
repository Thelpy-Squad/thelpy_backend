package thelpy.thelpy_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.config.*;
import thelpy.thelpy_backend.dto.homework.TaskListDto;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.ConfigService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ConfigController {

    private final ConfigService configService;

    // =========================================================================
    // 1. Mobile (Patient) Endpoints - Modular Configuration
    // =========================================================================

    @GetMapping("/patient/config")
    public ResponseEntity<?> getPatientConfig(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "false") boolean legacy
    ) {
        if (legacy) {
            return ResponseEntity.ok(configService.getFullConfigForMobile(principal.getId()));
        }
        return ResponseEntity.ok(configService.getGeneralConfig(principal.getId()));
    }

    @GetMapping("/patient/config/notes")
    public ResponseEntity<List<NoteSectionDto>> getPatientNoteSections(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(configService.getNoteSections(principal.getId()));
    }

    @GetMapping("/patient/config/emotions")
    public ResponseEntity<List<PatientEmotionDto>> getPatientEmotions(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(configService.getPatientEmotions(principal.getId()));
    }

    @GetMapping("/patient/config/homework")
    public ResponseEntity<TaskListDto> getPatientHomeworkConfig(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<TaskDefinitionDto> tasks = configService.getTaskDefinitions(principal.getId(), null);
        return ResponseEntity.ok(TaskListDto.builder().tasks(tasks).build());
    }

    // =========================================================================
    // 2. Web (Therapist) Endpoints - Modular Configuration
    // =========================================================================

    // --- General Config & Widgets ---

    @GetMapping("/patients/{id}/config")
    public ResponseEntity<GeneralConfigDto> getGeneralConfig(@PathVariable UUID id) {
        return ResponseEntity.ok(configService.getGeneralConfig(id));
    }

    @PutMapping("/patients/{id}/config")
    public ResponseEntity<GeneralConfigDto> updateGeneralConfig(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGeneralConfigDto dto
    ) {
        return ResponseEntity.ok(configService.updateGeneralConfig(id, dto));
    }

    // --- Note Sections ---

    @GetMapping("/patients/{id}/config/notes")
    public ResponseEntity<List<NoteSectionDto>> getNoteSections(@PathVariable UUID id) {
        return ResponseEntity.ok(configService.getNoteSections(id));
    }

    @PutMapping("/patients/{id}/config/notes")
    public ResponseEntity<List<NoteSectionDto>> updateNoteSections(
            @PathVariable UUID id,
            @Valid @RequestBody List<NoteSectionDto> sections
    ) {
        return ResponseEntity.ok(configService.updateNoteSections(id, sections));
    }

    // --- Patient Emotions ---

    @GetMapping("/patients/{id}/config/emotions")
    public ResponseEntity<List<PatientEmotionDto>> getEmotions(@PathVariable UUID id) {
        return ResponseEntity.ok(configService.getPatientEmotions(id));
    }

    @PutMapping("/patients/{id}/config/emotions")
    public ResponseEntity<List<PatientEmotionDto>> updateEmotions(
            @PathVariable UUID id,
            @Valid @RequestBody List<PatientEmotionDto> emotions
    ) {
        return ResponseEntity.ok(configService.updatePatientEmotions(id, emotions));
    }

    // --- Homework Task Definitions ---

    @GetMapping("/patients/{id}/config/homework")
    public ResponseEntity<List<TaskDefinitionDto>> getTaskDefinitions(
            @PathVariable UUID id,
            @RequestParam(required = false) Boolean activeOnly
    ) {
        return ResponseEntity.ok(configService.getTaskDefinitions(id, activeOnly));
    }

    @PostMapping("/patients/{id}/config/homework")
    public ResponseEntity<TaskDefinitionDto> createTask(
            @PathVariable UUID id,
            @Valid @RequestBody CreateTaskDto dto
    ) {
        TaskDefinitionDto created = configService.createTask(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/patients/{id}/config/homework/{taskId}")
    public ResponseEntity<TaskDefinitionDto> updateTask(
            @PathVariable UUID id,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskDto dto
    ) {
        return ResponseEntity.ok(configService.updateTask(taskId, dto));
    }

    @PatchMapping("/patients/{id}/config/homework/{taskId}/archive")
    public ResponseEntity<TaskDefinitionDto> archiveOrRestoreTask(
            @PathVariable UUID id,
            @PathVariable UUID taskId,
            @RequestParam(defaultValue = "false") boolean active
    ) {
        return ResponseEntity.ok(configService.archiveOrRestoreTask(taskId, active));
    }
}
