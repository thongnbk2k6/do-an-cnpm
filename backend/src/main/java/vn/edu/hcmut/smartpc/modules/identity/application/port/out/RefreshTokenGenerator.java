package vn.edu.hcmut.smartpc.modules.identity.application.port.out;

public interface RefreshTokenGenerator {
    /** Sinh token ngẫu nhiên: {@code raw} trả cho client, {@code hash} lưu vào DB. */
    GeneratedToken generate();

    /** Băm token client gửi lên để tra trong DB. */
    String hash(String rawToken);

    record GeneratedToken(String raw, String hash) { }
}
