package vn.edu.hcmut.smartpc.modules.recommendation.domain.error;


public interface ErrorCode {
    String name();

    ErrorKind kind();
}
