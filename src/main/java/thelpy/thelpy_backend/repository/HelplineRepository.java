package thelpy.thelpy_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import thelpy.thelpy_backend.entity.Helpline;

import java.util.List;
import java.util.UUID;

@Repository
public interface HelplineRepository extends JpaRepository<Helpline, UUID> {
    List<Helpline> findAllByOrderBySortOrderAsc();
}
