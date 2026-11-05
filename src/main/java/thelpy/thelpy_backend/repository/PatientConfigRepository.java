package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.PatientConfig;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientConfigRepository extends JpaRepository<PatientConfig, UUID> {
    Optional<PatientConfig> findByPatientId(UUID patientId);
    void deleteByPatientId(UUID patientId);
}
