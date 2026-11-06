package thelpy.thelpy_backend.dto.stress;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MomentBucketDto {
    @NotNull
    private LocalDate date;

    @NotNull
    private PartOfDay partOfDay;

    @NotNull
    private MomentSource source;

    @NotNull
    @Min(0)
    private Integer count;
}
