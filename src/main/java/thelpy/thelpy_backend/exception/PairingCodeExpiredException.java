package thelpy.thelpy_backend.exception;

public class PairingCodeExpiredException extends RuntimeException {
    public PairingCodeExpiredException(String message) {
        super(message);
    }
}
