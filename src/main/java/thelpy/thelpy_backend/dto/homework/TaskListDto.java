package thelpy.thelpy_backend.dto.homework;

import lombok.*;
import thelpy.thelpy_backend.dto.config.TaskDefinitionDto;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskListDto {
    private List<TaskDefinitionDto> tasks;
}
