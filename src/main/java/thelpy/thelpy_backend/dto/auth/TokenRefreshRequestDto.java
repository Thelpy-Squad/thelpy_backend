package thelpy.thelpy_backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenRefreshRequestDto {
    @NotBlank
    private String refreshToken;
}
