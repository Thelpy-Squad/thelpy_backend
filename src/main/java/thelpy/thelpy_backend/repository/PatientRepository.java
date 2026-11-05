package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.Patient;
import thelpy.thelpy_backend.entity.enums.PatientStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    List<Patient> findByTherapistId(UUID therapistId);
    List<Patient> findByTherapistIdAndStatus(UUID therapistId, PatientStatus status);
    Optional<Patient> findByIdAndTherapistId(UUID id, UUID therapistId);
}
