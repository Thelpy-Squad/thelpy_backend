package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.StressMoment;
import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StressMomentRepository extends JpaRepository<StressMoment, UUID> {
    List<StressMoment> findByPatientIdAndWeekStart(UUID patientId, LocalDate weekStart);
    List<StressMoment> findByPatientIdAndDateBetween(UUID patientId, LocalDate from, LocalDate to);
    Optional<StressMoment> findByPatientIdAndDateAndPartOfDayAndSource(UUID patientId, LocalDate date, PartOfDay partOfDay, MomentSource source);
    void deleteByPatientIdAndWeekStart(UUID patientId, LocalDate weekStart);
    void deleteByPatientId(UUID patientId);
}
