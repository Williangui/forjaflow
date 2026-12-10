package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.SecurityProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthenticationUseCase {
    private final SecurityProperties securityProperties;
    private final JwtTokenService tokens;

    public AuthenticatedUser authenticate(String username, String password) {
        boolean validUser = MessageDigest.isEqual(
                securityProperties.adminUser().getBytes(StandardCharsets.UTF_8),
                username.getBytes(StandardCharsets.UTF_8));
        boolean validPassword = MessageDigest.isEqual(
                securityProperties.adminPassword().getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8));
        if (!validUser || !validPassword) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        IssuedToken token = tokens.issue(securityProperties.adminUser());
        return new AuthenticatedUser(token.value(), token.expiresAt());
    }

}
