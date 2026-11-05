package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.PatientRefreshToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRefreshTokenRepository extends JpaRepository<PatientRefreshToken, UUID> {
    Optional<PatientRefreshToken> findByTokenHash(String tokenHash);
    List<PatientRefreshToken> findByPatientId(UUID patientId);
    void deleteByPatientId(UUID patientId);
}
