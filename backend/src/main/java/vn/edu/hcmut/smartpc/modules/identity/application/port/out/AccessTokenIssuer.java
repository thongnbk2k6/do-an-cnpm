package vn.edu.hcmut.smartpc.modules.identity.application.port.out;

import java.time.Instant;
import vn.edu.hcmut.smartpc.modules.identity.domain.User;

public interface AccessTokenIssuer {
    AccessToken issue(User user);

    record AccessToken(String value, Instant expiresAt) { }
}
