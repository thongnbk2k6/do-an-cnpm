package vn.edu.hcmut.smartpc.modules.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class RefreshTokenTest {
    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");

    @Test void newTokenIsUsableUntilItExpires() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), "hash", NOW, Duration.ofDays(7));

        assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(token.isUsable(NOW)).isTrue();
        assertThat(token.isUsable(NOW.plus(Duration.ofDays(7)).minusSeconds(1))).isTrue();
        assertThat(token.isUsable(NOW.plus(Duration.ofDays(7)))).isFalse();
    }

    @Test void revokedTokenIsNotUsable() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), "hash", NOW, Duration.ofDays(7));
        token.revoke(NOW.plusSeconds(60));

        assertThat(token.isUsable(NOW.plusSeconds(61))).isFalse();
    }

    @Test void revokingTwiceKeepsFirstRevocationTime() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), "hash", NOW, Duration.ofDays(7));
        token.revoke(NOW.plusSeconds(60));
        token.revoke(NOW.plusSeconds(120));

        assertThat(token.getRevokedAt()).isEqualTo(NOW.plusSeconds(60));
    }
}
