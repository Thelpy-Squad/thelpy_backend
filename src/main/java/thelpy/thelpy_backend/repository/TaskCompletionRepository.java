package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.TaskCompletion;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskCompletionRepository extends JpaRepository<TaskCompletion, UUID> {
    List<TaskCompletion> findByTaskId(UUID taskId);
    List<TaskCompletion> findByPatientId(UUID patientId);
    List<TaskCompletion> findByTaskIdAndCompletionDateBetween(UUID taskId, LocalDate from, LocalDate to);
    long countByTaskIdAndCompletionDateBetween(UUID taskId, LocalDate from, LocalDate to);
    void deleteByPatientId(UUID patientId);
}
