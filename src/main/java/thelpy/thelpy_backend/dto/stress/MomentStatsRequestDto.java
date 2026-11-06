package thelpy.thelpy_backend.dto.stress;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MomentStatsRequestDto {
    @NotEmpty
    private List<MomentBucketDto> buckets;
}
