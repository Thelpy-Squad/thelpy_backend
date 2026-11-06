package thelpy.thelpy_backend.exception;

public class TherapyAlreadyEndedException extends RuntimeException {
    public TherapyAlreadyEndedException(String message) {
        super(message);
    }
}
