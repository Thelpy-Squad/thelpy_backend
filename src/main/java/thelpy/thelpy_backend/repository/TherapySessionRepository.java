package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.TherapySession;
import thelpy.thelpy_backend.entity.enums.SessionStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TherapySessionRepository extends JpaRepository<TherapySession, UUID> {
    List<TherapySession> findByPatientIdOrderByStartsAtAsc(UUID patientId);
    List<TherapySession> findByPatientIdAndStatusOrderByStartsAtAsc(UUID patientId, SessionStatus status);
    List<TherapySession> findByPatientIdAndStatusAndStartsAtAfterOrderByStartsAtAsc(UUID patientId, SessionStatus status, OffsetDateTime after);
    List<TherapySession> findByTherapistIdAndStartsAtBetweenOrderByStartsAtAsc(UUID therapistId, OffsetDateTime from, OffsetDateTime to);
    List<TherapySession> findBySeriesId(UUID seriesId);
    void deleteBySeriesId(UUID seriesId);
    void deleteByPatientId(UUID patientId);
}
