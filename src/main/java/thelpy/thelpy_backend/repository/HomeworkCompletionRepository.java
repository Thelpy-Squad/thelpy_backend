package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.HomeworkCompletion;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface HomeworkCompletionRepository extends JpaRepository<HomeworkCompletion, UUID> {
    List<HomeworkCompletion> findByTaskId(UUID taskId);
    List<HomeworkCompletion> findByPatientId(UUID patientId);
    List<HomeworkCompletion> findByTaskIdAndCompletionDateBetween(UUID taskId, LocalDate from, LocalDate to);
    long countByTaskIdAndCompletionDateBetween(UUID taskId, LocalDate from, LocalDate to);
    void deleteByPatientId(UUID patientId);
}
