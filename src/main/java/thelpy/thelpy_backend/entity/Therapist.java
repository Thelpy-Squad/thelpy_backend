package thelpy.thelpy_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Therapist {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String email;

    private String googleId;

    private String passwordHash;

    private String title;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String surname;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
