package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import br.com.forjaflow.shared.domain.ApplicationUser;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.SecurityProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Comparator;
import br.com.forjaflow.shared.config.CompanyTenantIdentifierResolver;

@Service
@RequiredArgsConstructor
public class AuthenticationUseCase {
    private final SecurityProperties securityProperties;
    private final JwtTokenService tokens;
    private final ApplicationUserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public AuthenticatedUser authenticate(String username, String password) {
        boolean validUser = MessageDigest.isEqual(
                securityProperties.adminUser().getBytes(StandardCharsets.UTF_8),
                username.getBytes(StandardCharsets.UTF_8));
        boolean validPassword = MessageDigest.isEqual(
                securityProperties.adminPassword().getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8));
        if (validUser && validPassword) {
            IssuedToken token = tokens.issue(securityProperties.adminUser(), "ADMIN",
                    CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
            return new AuthenticatedUser(token.value(), token.expiresAt(),
                    securityProperties.adminUser(), securityProperties.adminUser(), "ADMIN",
                    CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
        }

        ApplicationUser user = users.findWithCompaniesByUsernameIgnoreCase(username).orElse(null);
        if (user == null || !user.isActive()
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        var company = user.getCompanies().stream()
                .filter(br.com.forjaflow.shared.domain.Company::isActive)
                .min(Comparator.comparing(br.com.forjaflow.shared.domain.Company::getName))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Usuário não está vinculado a uma empresa ativa."));
        IssuedToken token = tokens.issue(user.getUsername(), user.getRole().name(), company.getId());
        return new AuthenticatedUser(token.value(), token.expiresAt(),
                user.getUsername(), user.getName(), user.getRole().name(), company.getId());
    }

}
