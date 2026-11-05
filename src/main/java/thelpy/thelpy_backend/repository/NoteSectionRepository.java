package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.NoteSection;
import thelpy.thelpy_backend.entity.NoteSectionId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NoteSectionRepository extends JpaRepository<NoteSection, NoteSectionId> {
    List<NoteSection> findByPatientIdOrderBySortOrderAsc(UUID patientId);
    Optional<NoteSection> findByPatientIdAndId(UUID patientId, String id);
    void deleteByPatientId(UUID patientId);
    void deleteByPatientIdAndId(UUID patientId, String id);
}
