package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.task.TaskCompletionDto;
import thelpy.thelpy_backend.entity.TaskCompletion;

import java.util.UUID;

@Component
public class TaskMapper {

    public TaskCompletionDto toCompletionDto(TaskCompletion entity) {
        if (entity == null) return null;
        return TaskCompletionDto.builder()
                .id(entity.getId())
                .taskId(entity.getTaskId())
                .patientId(entity.getPatientId())
                .completionDate(entity.getCompletionDate())
                .note(entity.getNote())
                .completedAt(entity.getCompletedAt())
                .build();
    }

    public TaskCompletion toCompletionEntity(UUID taskId, UUID patientId, TaskCompletionDto dto) {
        if (dto == null) return null;
        return TaskCompletion.builder()
                .id(dto.getId() != null ? dto.getId() : UUID.randomUUID())
                .taskId(taskId)
                .patientId(patientId)
                .completionDate(dto.getCompletionDate())
                .note(dto.getNote())
                .build();
    }
}
