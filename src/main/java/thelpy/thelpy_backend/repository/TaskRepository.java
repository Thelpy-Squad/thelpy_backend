package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.Task;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {
    List<Task> findByPatientId(UUID patientId);
    List<Task> findByPatientIdAndActive(UUID patientId, Boolean active);
    Optional<Task> findByIdAndPatientId(UUID id, UUID patientId);
    void deleteByPatientId(UUID patientId);
}
