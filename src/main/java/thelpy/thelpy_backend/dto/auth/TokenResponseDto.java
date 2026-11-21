package thelpy.thelpy_backend.dto.auth;

import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenResponseDto {
    private String accessToken;
    private String refreshToken;
    private Integer expiresIn;
    private UUID patientId;
    private String alias;
}
