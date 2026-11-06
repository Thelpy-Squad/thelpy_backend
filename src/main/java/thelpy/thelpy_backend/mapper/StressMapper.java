package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.stress.MomentBucketDto;
import thelpy.thelpy_backend.entity.StressMoment;

import java.time.LocalDate;
import java.util.UUID;

@Component
public class StressMapper {

    public MomentBucketDto toBucketDto(StressMoment entity) {
        if (entity == null) return null;
        return MomentBucketDto.builder()
                .date(entity.getDate())
                .partOfDay(entity.getPartOfDay())
                .source(entity.getSource())
                .count(entity.getCount())
                .build();
    }

    public StressMoment toMomentEntity(UUID patientId, LocalDate weekStart, MomentBucketDto dto) {
        if (dto == null) return null;
        return StressMoment.builder()
                .patientId(patientId)
                .weekStart(weekStart)
                .date(dto.getDate())
                .partOfDay(dto.getPartOfDay())
                .source(dto.getSource())
                .count(dto.getCount() != null ? dto.getCount() : 0)
                .build();
    }
}
