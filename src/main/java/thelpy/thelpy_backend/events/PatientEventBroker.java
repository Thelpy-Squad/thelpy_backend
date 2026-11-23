package thelpy.thelpy_backend.events;

import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class PatientEventBroker {

    private final ConcurrentHashMap<UUID, Set<SseEmitter>> subscribers = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID patientId, Integer currentConfigVersion) {
        SseEmitter emitter = new SseEmitter(0L);
        Set<SseEmitter> patientEmitters = subscribers.computeIfAbsent(patientId, ignored -> new CopyOnWriteArraySet<>());
        patientEmitters.add(emitter);

        Runnable cleanup = () -> removeEmitter(patientId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ignored -> cleanup.run());

        PatientEventPayload connected = PatientEventPayload.builder()
                .type(PatientEventType.CONNECTED)
                .patientId(patientId)
                .configVersion(currentConfigVersion)
                .occurredAt(Instant.now())
                .build();

        if (!sendEvent(emitter, PatientEventType.CONNECTED.name(), connected)) {
            removeEmitter(patientId, emitter);
        }

        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPatientDomainEvent(PatientDomainEvent event) {
        publish(event.patientId(), event.type(), event.configVersion());
    }

    public void publish(UUID patientId, PatientEventType type, Integer configVersion) {
        Set<SseEmitter> patientEmitters = subscribers.get(patientId);
        if (patientEmitters == null || patientEmitters.isEmpty()) {
            return;
        }

        PatientEventPayload payload = PatientEventPayload.builder()
                .type(type)
                .patientId(patientId)
                .configVersion(configVersion)
                .occurredAt(Instant.now())
                .build();

        for (SseEmitter emitter : patientEmitters) {
            boolean sent = sendEvent(emitter, type.name(), payload);
            if (!sent) {
                removeEmitter(patientId, emitter);
            } else if (type == PatientEventType.PATIENT_DELETED) {
                emitter.complete();
                removeEmitter(patientId, emitter);
            }
        }
    }

    @Scheduled(fixedDelay = 25_000L)
    public void sendHeartbeats() {
        if (subscribers.isEmpty()) {
            return;
        }
        subscribers.forEach((patientId, emitters) -> {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException ex) {
                    removeEmitter(patientId, emitter);
                }
            }
        });
    }

    public int activeSubscriberCount(UUID patientId) {
        Set<SseEmitter> emitters = subscribers.get(patientId);
        return emitters == null ? 0 : emitters.size();
    }

    private boolean sendEvent(SseEmitter emitter, String eventName, PatientEventPayload payload) {
        try {
            emitter.send(
                    SseEmitter.event()
                            .name(eventName)
                            .data(payload, MediaType.APPLICATION_JSON)
            );
            return true;
        } catch (IOException | IllegalStateException ex) {
            return false;
        }
    }

    private void removeEmitter(UUID patientId, SseEmitter emitter) {
        subscribers.computeIfPresent(patientId, (ignored, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }
}
