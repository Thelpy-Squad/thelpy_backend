package thelpy.thelpy_backend.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPrincipal implements Serializable {
    private UUID id;
    private String role; // "PATIENT" or "THERAPIST"
}
