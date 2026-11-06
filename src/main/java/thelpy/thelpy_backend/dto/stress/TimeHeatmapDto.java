package thelpy.thelpy_backend.dto.stress;

import lombok.*;
import thelpy.thelpy_backend.entity.enums.PartOfDay;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeHeatmapDto {
    private PartOfDay partOfDay;
    private int count;
    private double percentage;
}
