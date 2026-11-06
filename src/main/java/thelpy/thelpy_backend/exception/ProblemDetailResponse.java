package thelpy.thelpy_backend.exception;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProblemDetailResponse {
    @Builder.Default
    private String type = "about:blank";
    private String title;
    private int status;
    private String detail;
    private String code;
}
