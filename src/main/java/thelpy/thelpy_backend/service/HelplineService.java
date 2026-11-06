package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.helpline.HelplineDto;
import thelpy.thelpy_backend.mapper.HelplineMapper;
import thelpy.thelpy_backend.repository.HelplineRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HelplineService {

    private final HelplineRepository helplineRepository;
    private final HelplineMapper helplineMapper;

    public List<HelplineDto> getHelplines() {
        return helplineRepository.findAllByOrderBySortOrderAsc().stream()
                .map(helplineMapper::toDto)
                .collect(Collectors.toList());
    }
}
