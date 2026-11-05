package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.Therapist;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TherapistRepository extends JpaRepository<Therapist, UUID> {
    Optional<Therapist> findByEmail(String email);
    Optional<Therapist> findByGoogleId(String googleId);
    boolean existsByEmail(String email);
}
