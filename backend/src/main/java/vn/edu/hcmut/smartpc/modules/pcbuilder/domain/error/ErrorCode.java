package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error;

/** Mã lỗi ổn định cho client. Enum triển khai được name() từ Enum. */
public interface ErrorCode {
    String name();

    ErrorKind kind();
}
