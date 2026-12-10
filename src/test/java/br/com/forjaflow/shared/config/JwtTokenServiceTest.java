package br.com.forjaflow.shared.config;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {
    @Test
    void issuesAndDecodesSignedTokens() {
        String secret = Base64.getEncoder().encodeToString(new byte[32]);
        JwtTokenService service = new JwtTokenService(new SecurityProperties("admin", "password", secret));

        IssuedToken token = service.issue("admin");
        JwtDecoder decoder = service.decoder();

        assertThat(decoder.decode(token.value()).getSubject()).isEqualTo("admin");
        assertThat(token.expiresAt()).isAfter(java.time.Instant.now());
    }

    @Test
    void rejectsInvalidSigningSecrets() {
        assertThatThrownBy(() -> new JwtTokenService(new SecurityProperties("admin", "password", "invalid")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(ErrorMessages.JWT_SECRET_CONFIGURATION_INVALID);
    }
}
