package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

public class InvalidAiOutputException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidAiOutputException(String message) {
        super(message);
    }

    public InvalidAiOutputException(String message, Throwable cause) {
        super(message, cause);
    }
}
