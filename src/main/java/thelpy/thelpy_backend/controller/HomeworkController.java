package thelpy.thelpy_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import thelpy.thelpy_backend.dto.config.TaskDefinitionDto;
import thelpy.thelpy_backend.dto.homework.TaskCompletionDto;
import thelpy.thelpy_backend.dto.homework.TaskListDto;
import thelpy.thelpy_backend.dto.homework.WeeklyTaskProgressDto;
import thelpy.thelpy_backend.security.UserPrincipal;
import thelpy.thelpy_backend.service.ConfigService;
import thelpy.thelpy_backend.service.HomeworkService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class HomeworkController {

    private final HomeworkService homeworkService;
    private final ConfigService configService;

    // =========================================================================
    // 1. Mobile (Patient) Endpoints
    // =========================================================================

    @GetMapping("/patient/tasks")
    public ResponseEntity<TaskListDto> getPatientTasks(@AuthenticationPrincipal UserPrincipal principal) {
        List<TaskDefinitionDto> tasks = configService.getTaskDefinitions(principal.getId(), null);
        return ResponseEntity.ok(TaskListDto.builder().tasks(tasks).build());
    }

    @PostMapping("/patient/tasks/{taskId}/completions")
    public ResponseEntity<TaskCompletionDto> completeTask(
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskCompletionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        TaskCompletionDto result = homeworkService.completeTask(taskId, principal.getId(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    // =========================================================================
    // 2. Web (Therapist) Endpoints - Analytics & History
    // =========================================================================

    @GetMapping("/patients/{id}/homework/progress")
    public ResponseEntity<WeeklyTaskProgressDto> getWeeklyProgress(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        WeeklyTaskProgressDto progress = homeworkService.calculateWeeklyProgress(id, from, to);
        return ResponseEntity.ok(progress);
    }

    @GetMapping("/patients/{id}/homework/{taskId}/completions")
    public ResponseEntity<List<TaskCompletionDto>> getTaskCompletionsHistory(
            @PathVariable UUID id,
            @PathVariable UUID taskId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        List<TaskCompletionDto> history = homeworkService.getTaskCompletionsHistory(taskId, from, to);
        return ResponseEntity.ok(history);
    }
}
