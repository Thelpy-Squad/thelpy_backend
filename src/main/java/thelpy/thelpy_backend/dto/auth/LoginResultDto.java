package thelpy.thelpy_backend.dto.auth;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResultDto {
    private boolean ok;
    private TherapistProfileDto therapist;
    private String token;
    private String error;
}
