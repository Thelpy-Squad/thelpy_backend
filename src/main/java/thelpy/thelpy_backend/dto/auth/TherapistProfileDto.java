package thelpy.thelpy_backend.dto.auth;

import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TherapistProfileDto {
    private UUID id;
    private String email;
    private String name;
    private String surname;
    private String title;
    private String displayName;
}
