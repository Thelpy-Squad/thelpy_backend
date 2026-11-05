package thelpy.thelpy_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TherapySessionSeries {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private UUID therapistId;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(length = 5, nullable = false)
    private String startTime;

    @Builder.Default
    @Column(nullable = false)
    private Integer durationMinutes = 50;

    @Builder.Default
    @Column(nullable = false)
    private Integer intervalWeeks = 1;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
