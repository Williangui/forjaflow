package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.config.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticationUseCaseTest {
    @Test
    void authenticatesConfiguredCredentials() {
        SecurityProperties properties = new SecurityProperties("admin", "password", "secret");
        JwtTokenService tokens = mock(JwtTokenService.class);
        Instant expiry = Instant.now().plusSeconds(60);
        when(tokens.issue("admin")).thenReturn(new IssuedToken("token-value", expiry));
        AuthenticationUseCase useCase = new AuthenticationUseCase(properties, tokens);

        assertThat(useCase.authenticate("admin", "password").accessToken()).isEqualTo("token-value");
        verify(tokens).issue("admin");
    }

    @Test
    void rejectsInvalidUsernameAndPassword() {
        AuthenticationUseCase useCase = new AuthenticationUseCase(
                new SecurityProperties("admin", "password", "secret"), mock(JwtTokenService.class));

        assertThatThrownBy(() -> useCase.authenticate("wrong", "password"))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> useCase.authenticate("admin", "wrong"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
