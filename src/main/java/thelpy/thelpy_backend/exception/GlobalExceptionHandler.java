package thelpy.thelpy_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidPairingCodeException.class)
    public ResponseEntity<ProblemDetailResponse> handleInvalidPairingCode(InvalidPairingCodeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Not Found")
                        .status(HttpStatus.NOT_FOUND.value())
                        .detail(ex.getMessage())
                        .code("INVALID_CODE")
                        .build()
        );
    }

    @ExceptionHandler(PairingCodeExpiredException.class)
    public ResponseEntity<ProblemDetailResponse> handlePairingCodeExpired(PairingCodeExpiredException ex) {
        return ResponseEntity.status(HttpStatus.GONE).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Gone")
                        .status(HttpStatus.GONE.value())
                        .detail(ex.getMessage())
                        .code("EXPIRED_CODE")
                        .build()
        );
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ProblemDetailResponse> handleInvalidToken(InvalidTokenException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Unauthorized")
                        .status(HttpStatus.UNAUTHORIZED.value())
                        .detail(ex.getMessage())
                        .code("INVALID_REFRESH")
                        .build()
        );
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ProblemDetailResponse> handleAuthenticationFailed(AuthenticationFailedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Unauthorized")
                        .status(HttpStatus.UNAUTHORIZED.value())
                        .detail(ex.getMessage())
                        .code("INVALID_CREDENTIALS")
                        .build()
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetailResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Not Found")
                        .status(HttpStatus.NOT_FOUND.value())
                        .detail(ex.getMessage())
                        .code("NOT_FOUND")
                        .build()
        );
    }

    @ExceptionHandler(TherapyAlreadyEndedException.class)
    public ResponseEntity<ProblemDetailResponse> handleTherapyAlreadyEnded(TherapyAlreadyEndedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Conflict")
                        .status(HttpStatus.CONFLICT.value())
                        .detail(ex.getMessage())
                        .code("THERAPY_ENDED")
                        .build()
        );
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ProblemDetailResponse> handleDuplicateResource(DuplicateResourceException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Conflict")
                        .status(HttpStatus.CONFLICT.value())
                        .detail(ex.getMessage())
                        .code("DUPLICATE_RESOURCE")
                        .build()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetailResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Unprocessable Entity")
                        .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                        .detail(message)
                        .code("VALIDATION_ERROR")
                        .build()
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetailResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Unprocessable Entity")
                        .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                        .detail(ex.getMessage())
                        .code("INVALID_INPUT")
                        .build()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetailResponse> handleGeneralException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ProblemDetailResponse.builder()
                        .type("about:blank")
                        .title("Internal Server Error")
                        .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                        .detail(ex.getMessage())
                        .code("INTERNAL_ERROR")
                        .build()
        );
    }
}
