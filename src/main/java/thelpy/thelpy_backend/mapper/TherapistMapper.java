package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.auth.TherapistProfileDto;
import thelpy.thelpy_backend.entity.Therapist;

@Component
public class TherapistMapper {

    public TherapistProfileDto toProfileDto(Therapist entity) {
        if (entity == null) return null;
        String displayName = entity.getTitle() != null && !entity.getTitle().isBlank()
                ? entity.getTitle() + " " + entity.getName() + " " + entity.getSurname()
                : entity.getName() + " " + entity.getSurname();

        return TherapistProfileDto.builder()
                .id(entity.getId())
                .email(entity.getEmail())
                .name(entity.getName())
                .surname(entity.getSurname())
                .title(entity.getTitle())
                .displayName(displayName)
                .build();
    }
}
