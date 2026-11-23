package thelpy.thelpy_backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import thelpy.thelpy_backend.entity.PatientConfig;
import thelpy.thelpy_backend.events.PatientEventBroker;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.repository.PatientConfigRepository;
import thelpy.thelpy_backend.repository.PatientRepository;
import thelpy.thelpy_backend.security.UserPrincipal;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class PatientEventsController {

    private final PatientEventBroker patientEventBroker;
    private final PatientRepository patientRepository;
    private final PatientConfigRepository patientConfigRepository;

    @GetMapping(path = "/patient/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamPatientEvents(@AuthenticationPrincipal UserPrincipal principal) {
        UUID patientId = principal.getId();
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        Integer currentVersion = patientConfigRepository.findByPatientId(patientId)
                .map(PatientConfig::getVersion)
                .orElse(null);

        return patientEventBroker.subscribe(patientId, currentVersion);
    }
}
