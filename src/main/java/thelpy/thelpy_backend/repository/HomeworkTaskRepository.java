package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.HomeworkTask;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HomeworkTaskRepository extends JpaRepository<HomeworkTask, UUID> {
    List<HomeworkTask> findByPatientId(UUID patientId);
    List<HomeworkTask> findByPatientIdAndActive(UUID patientId, Boolean active);
    Optional<HomeworkTask> findByIdAndPatientId(UUID id, UUID patientId);
    void deleteByPatientId(UUID patientId);
}
