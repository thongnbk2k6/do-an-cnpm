package vn.edu.hcmut.smartpc.modules.identity.adapter.out.security;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.shared.security.JwtProperties;
import static org.assertj.core.api.Assertions.*;

class SecurityAdaptersTest {
    @Test void bcryptHashIsSaltedAndVerifiable() {
        var hasher = new BcryptPasswordHasher();
        String first = hasher.hash("matkhau123");
        String second = hasher.hash("matkhau123");

        assertThat(first).isNotEqualTo("matkhau123").startsWith("$2");
        assertThat(first).isNotEqualTo(second);
        assertThat(hasher.matches("matkhau123", first)).isTrue();
        assertThat(hasher.matches("sai-mat-khau", first)).isFalse();
    }

    @Test void refreshTokensAreRandomAndHashedAsSha256Hex() {
        var generator = new SecureRandomRefreshTokenGenerator();
        var first = generator.generate();
        var second = generator.generate();

        assertThat(first.raw()).isNotEqualTo(second.raw()).hasSize(43);
        assertThat(first.hash()).matches("[0-9a-f]{64}").isNotEqualTo(first.raw());
        assertThat(generator.hash(first.raw())).isEqualTo(first.hash());
    }

    @Test void jwtPropertiesRejectShortSecretAndNonPositiveTtl() {
        assertThatIllegalStateException().isThrownBy(() ->
                new JwtProperties("too-short", Duration.ofMinutes(15), Duration.ofDays(7)));
        assertThatIllegalStateException().isThrownBy(() ->
                new JwtProperties("x".repeat(32), Duration.ZERO, Duration.ofDays(7)));
        assertThatIllegalStateException().isThrownBy(() ->
                new JwtProperties("x".repeat(32), Duration.ofMinutes(15), null));
    }
}
