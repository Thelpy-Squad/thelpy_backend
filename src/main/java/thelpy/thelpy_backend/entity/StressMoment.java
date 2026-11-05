package thelpy.thelpy_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;
import thelpy.thelpy_backend.entity.enums.MomentSource;
import thelpy.thelpy_backend.entity.enums.PartOfDay;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StressMoment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private LocalDate weekStart;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartOfDay partOfDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MomentSource source;

    @Builder.Default
    @Column(nullable = false)
    private Integer count = 0;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
