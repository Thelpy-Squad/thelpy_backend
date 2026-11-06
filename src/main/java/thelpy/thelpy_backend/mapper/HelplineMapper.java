package thelpy.thelpy_backend.mapper;

import org.springframework.stereotype.Component;
import thelpy.thelpy_backend.dto.helpline.HelplineDto;
import thelpy.thelpy_backend.entity.Helpline;

@Component
public class HelplineMapper {

    public HelplineDto toDto(Helpline entity) {
        if (entity == null) return null;
        return HelplineDto.builder()
                .id(entity.getId())
                .name(entity.getName())
                .number(entity.getNumber())
                .availability(entity.getAvailability())
                .chatLabel(entity.getChatLabel())
                .chatUrl(entity.getChatUrl())
                .emphasized(entity.getEmphasized())
                .sortOrder(entity.getSortOrder())
                .build();
    }
}
