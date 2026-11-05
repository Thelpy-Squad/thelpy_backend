package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.PatientEmotion;

import java.util.List;
import java.util.UUID;

@Repository
public interface PatientEmotionRepository extends JpaRepository<PatientEmotion, UUID> {
    List<PatientEmotion> findByPatientIdOrderBySortOrderAsc(UUID patientId);
    void deleteByPatientId(UUID patientId);
}
