package thelpy.thelpy_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(unique = true, nullable = false)
    private UUID patientId;

    @Builder.Default
    @Column(nullable = false)
    private Integer version = 1;

    @Builder.Default
    @Column(nullable = false)
    private Boolean widgetMoments = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean widgetWellbeingRating = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean widgetHomework = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean widgetNotes = true;

    @Builder.Default
    @Column(nullable = false)
    private Integer learningPeriodDays = 14;

    @Builder.Default
    @Column(nullable = false)
    private Integer dailyPromptLimit = 3;

    @Builder.Default
    @Column(length = 5, nullable = false)
    private String quietHoursStart = "22:00";

    @Builder.Default
    @Column(length = 5, nullable = false)
    private String quietHoursEnd = "07:00";

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
