package thelpy.thelpy_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import thelpy.thelpy_backend.dto.helpline.HelplineDto;
import thelpy.thelpy_backend.service.HelplineService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class HelplineController {

    private final HelplineService helplineService;

    @GetMapping("/helplines")
    public ResponseEntity<List<HelplineDto>> getHelplines() {
        List<HelplineDto> helplines = helplineService.getHelplines();
        return ResponseEntity.ok(helplines);
    }
}
