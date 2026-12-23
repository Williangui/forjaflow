package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.config.SecurityProperties;
import br.com.forjaflow.shared.config.CompanyTenantIdentifierResolver;
import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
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
        when(tokens.issue("admin", "ADMIN", CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID))
                .thenReturn(new IssuedToken("token-value", expiry));
        ApplicationUserRepository users = mock(ApplicationUserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuthenticationUseCase useCase = new AuthenticationUseCase(properties, tokens, users, encoder);

        var authenticated = useCase.authenticate("admin", "password");
        assertThat(authenticated.accessToken()).isEqualTo("token-value");
        assertThat(authenticated.displayName()).isEqualTo("admin");
        verify(tokens).issue("admin", "ADMIN", CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
    }

    @Test
    void rejectsInvalidUsernameAndPassword() {
        AuthenticationUseCase useCase = new AuthenticationUseCase(
                new SecurityProperties("admin", "password", "secret"), mock(JwtTokenService.class),
                mock(ApplicationUserRepository.class), mock(PasswordEncoder.class));

        assertThatThrownBy(() -> useCase.authenticate("wrong", "password"))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> useCase.authenticate("admin", "wrong"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
