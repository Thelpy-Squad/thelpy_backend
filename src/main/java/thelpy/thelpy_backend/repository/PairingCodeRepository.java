package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.PairingCode;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PairingCodeRepository extends JpaRepository<PairingCode, Long> {
    Optional<PairingCode> findByCode(String code);
    Optional<PairingCode> findFirstByPatientIdAndUsedAtIsNullOrderByCreatedAtDesc(UUID patientId);
    void deleteByPatientId(UUID patientId);
}
