package thelpy.thelpy_backend.entity;

import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteSectionId implements Serializable {
    private UUID patientId;
    private String id;
}
