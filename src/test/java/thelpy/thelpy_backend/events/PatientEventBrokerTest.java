package thelpy.thelpy_backend.events;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PatientEventBrokerTest {

    @Test
    void shouldRegisterAndCleanUpSubscriberOnPatientDeleted() {
        PatientEventBroker broker = new PatientEventBroker();
        UUID patientId = UUID.randomUUID();

        SseEmitter emitter = broker.subscribe(patientId, 3);
        assertNotNull(emitter);
        assertEquals(1, broker.activeSubscriberCount(patientId));

        broker.onPatientDomainEvent(new PatientDomainEvent(patientId, PatientEventType.CONFIG_UPDATED, 4));
        assertEquals(1, broker.activeSubscriberCount(patientId));

        broker.onPatientDomainEvent(new PatientDomainEvent(patientId, PatientEventType.PATIENT_DELETED, null));
        assertEquals(0, broker.activeSubscriberCount(patientId));
    }
}
