package services;

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException() {
        super("Unauthorized.");
    }
}
