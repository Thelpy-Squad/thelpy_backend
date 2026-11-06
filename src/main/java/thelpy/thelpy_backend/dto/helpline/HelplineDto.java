package thelpy.thelpy_backend.dto.helpline;

import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HelplineDto {
    private UUID id;
    private String name;
    private String number;
    private String availability;
    private String chatLabel;
    private String chatUrl;
    private Boolean emphasized;
    private Integer sortOrder;
}
