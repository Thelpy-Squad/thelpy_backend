package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.TherapySessionSeries;

import java.util.List;
import java.util.UUID;

@Repository
public interface TherapySessionSeriesRepository extends JpaRepository<TherapySessionSeries, UUID> {
    List<TherapySessionSeries> findByPatientId(UUID patientId);
    List<TherapySessionSeries> findByTherapistId(UUID therapistId);
    void deleteByPatientId(UUID patientId);
}
