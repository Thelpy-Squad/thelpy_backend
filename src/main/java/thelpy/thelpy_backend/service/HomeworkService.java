package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.homework.TaskCompletionDto;
import thelpy.thelpy_backend.dto.homework.TaskProgressItemDto;
import thelpy.thelpy_backend.dto.homework.WeeklyTaskProgressDto;
import thelpy.thelpy_backend.entity.HomeworkCompletion;
import thelpy.thelpy_backend.entity.HomeworkTask;
import thelpy.thelpy_backend.entity.enums.TaskKind;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.mapper.ConfigMapper;
import thelpy.thelpy_backend.mapper.HomeworkMapper;
import thelpy.thelpy_backend.repository.HomeworkCompletionRepository;
import thelpy.thelpy_backend.repository.HomeworkTaskRepository;
import thelpy.thelpy_backend.repository.PatientRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class HomeworkService {

    private final HomeworkCompletionRepository homeworkCompletionRepository;
    private final HomeworkTaskRepository homeworkTaskRepository;
    private final PatientRepository patientRepository;
    private final HomeworkMapper homeworkMapper;

    public TaskCompletionDto completeTask(UUID taskId, UUID patientId, TaskCompletionDto dto) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        homeworkTaskRepository.findByIdAndPatientId(taskId, patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId + " for patient: " + patientId));

        // Idempotency: if completion id already exists, return existing completion
        if (dto.getId() != null) {
            Optional<HomeworkCompletion> existing = homeworkCompletionRepository.findById(dto.getId());
            if (existing.isPresent()) {
                return homeworkMapper.toCompletionDto(existing.get());
            }
        }

        HomeworkCompletion entity = homeworkMapper.toCompletionEntity(taskId, patientId, dto);
        HomeworkCompletion saved = homeworkCompletionRepository.save(entity);
        return homeworkMapper.toCompletionDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskCompletionDto> getTaskCompletionsHistory(UUID taskId, LocalDate from, LocalDate to) {
        if (!homeworkTaskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Task not found with id: " + taskId);
        }

        List<HomeworkCompletion> completions;
        if (from != null && to != null) {
            completions = homeworkCompletionRepository.findByTaskIdAndCompletionDateBetween(taskId, from, to);
        } else {
            completions = homeworkCompletionRepository.findByTaskId(taskId);
        }

        return completions.stream()
                .map(homeworkMapper::toCompletionDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WeeklyTaskProgressDto calculateWeeklyProgress(UUID patientId, LocalDate from, LocalDate to) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        if (from == null) from = LocalDate.now().minusDays(6);
        if (to == null) to = LocalDate.now();

        List<HomeworkTask> tasks = homeworkTaskRepository.findByPatientIdAndActive(patientId, true);
        List<TaskProgressItemDto> progressItems = new ArrayList<>();

        int totalRequiredAcrossTasks = 0;
        int totalCompletedAcrossTasks = 0;

        for (HomeworkTask task : tasks) {
            List<HomeworkCompletion> completions = homeworkCompletionRepository
                    .findByTaskIdAndCompletionDateBetween(task.getId(), from, to);

            List<LocalDate> completionDates = completions.stream()
                    .map(HomeworkCompletion::getCompletionDate)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());

            List<String> taskDays = ConfigMapper.parseDaysOfWeek(task.getDaysOfWeek());
            int requiredCount;

            if (task.getKind() == TaskKind.ONCE) {
                requiredCount = 1;
            } else {
                // RECURRING: count how many target days of week fall in [from, to]
                requiredCount = calculateRequiredOccurrences(taskDays, from, to);
            }

            int completedCount = completionDates.size();
            double progressPercent = requiredCount > 0
                    ? Math.min(100.0, (completedCount * 100.0) / requiredCount)
                    : 100.0;

            progressItems.add(TaskProgressItemDto.builder()
                    .taskId(task.getId())
                    .title(task.getTitle())
                    .kind(task.getKind())
                    .icon(task.getIcon())
                    .requiredCount(requiredCount)
                    .completedCount(completedCount)
                    .progressPercent(Math.round(progressPercent * 10.0) / 10.0)
                    .daysOfWeek(taskDays)
                    .completionDates(completionDates)
                    .build());

            totalRequiredAcrossTasks += requiredCount;
            totalCompletedAcrossTasks += Math.min(completedCount, requiredCount);
        }

        double overallProgressPercent = totalRequiredAcrossTasks > 0
                ? Math.min(100.0, (totalCompletedAcrossTasks * 100.0) / totalRequiredAcrossTasks)
                : 100.0;

        return WeeklyTaskProgressDto.builder()
                .patientId(patientId)
                .from(from)
                .to(to)
                .totalTasks(tasks.size())
                .completedTasks((int) progressItems.stream().filter(p -> p.getCompletedCount() >= p.getRequiredCount()).count())
                .overallProgressPercent(Math.round(overallProgressPercent * 10.0) / 10.0)
                .items(progressItems)
                .build();
    }

    private int calculateRequiredOccurrences(List<String> targetDays, LocalDate from, LocalDate to) {
        if (targetDays == null || targetDays.isEmpty()) {
            return (int) java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
        }

        Set<DayOfWeek> targetDayOfWeeks = targetDays.stream()
                .map(this::mapToDayOfWeek)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (targetDayOfWeeks.isEmpty()) {
            return (int) java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
        }

        int count = 0;
        LocalDate current = from;
        while (!current.isAfter(to)) {
            if (targetDayOfWeeks.contains(current.getDayOfWeek())) {
                count++;
            }
            current = current.plusDays(1);
        }
        return count;
    }

    private DayOfWeek mapToDayOfWeek(String dayStr) {
        if (dayStr == null) return null;
        return switch (dayStr.trim().toUpperCase()) {
            case "MON", "MONDAY" -> DayOfWeek.MONDAY;
            case "TUE", "TUESDAY" -> DayOfWeek.TUESDAY;
            case "WED", "WEDNESDAY" -> DayOfWeek.WEDNESDAY;
            case "THU", "THURSDAY" -> DayOfWeek.THURSDAY;
            case "FRI", "FRIDAY" -> DayOfWeek.FRIDAY;
            case "SAT", "SATURDAY" -> DayOfWeek.SATURDAY;
            case "SUN", "SUNDAY" -> DayOfWeek.SUNDAY;
            default -> null;
        };
    }
}
