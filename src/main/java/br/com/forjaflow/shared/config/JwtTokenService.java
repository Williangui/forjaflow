package br.com.forjaflow.shared.config;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtTokenService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private final SecretKey signingKey;

    public JwtTokenService(SecurityProperties securityProperties) {
        try {
            this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(securityProperties.jwtSecret()));
        } catch (RuntimeException exception) {
            throw new IllegalStateException(ErrorMessages.JWT_SECRET_CONFIGURATION_INVALID, exception);
        }
    }

    public IssuedToken issue(String username) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(TOKEN_LIFETIME);
        String token = Jwts.builder()
                .subject(username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    public JwtDecoder decoder() {
        return NimbusJwtDecoder.withSecretKey(signingKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

}
