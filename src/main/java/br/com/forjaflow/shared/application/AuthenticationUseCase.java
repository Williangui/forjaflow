package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import br.com.forjaflow.shared.domain.ApplicationUser;
import br.com.forjaflow.shared.domain.UserRole;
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
import java.util.Comparator;
import br.com.forjaflow.shared.config.CompanyTenantIdentifierResolver;

@Service
@RequiredArgsConstructor
public class AuthenticationUseCase {
    private final SecurityProperties securityProperties;
    private final JwtTokenService tokens;
    private final ApplicationUserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthenticatedUser authenticate(String username, String password) {
        ApplicationUser user = users.findWithCompaniesByUsernameIgnoreCase(username).orElse(null);
        if (user != null && user.isActive()
                && passwordEncoder.matches(password, user.getPasswordHash())) {
            if (isConfiguredAdmin(user.getUsername())) {
                user.setRole(UserRole.ADMIN);
                return authenticateConfiguredAdmin(user.getUsername(), user.getName());
            }
            return authenticateUser(user);
        }

        if (user == null && isConfiguredAdminCredentials(username, password)) {
            ApplicationUser admin = users.save(new ApplicationUser(
                    securityProperties.adminUser(),
                    securityProperties.adminUser(),
                    passwordEncoder.encode(securityProperties.adminPassword()),
                    UserRole.ADMIN));
            return authenticateConfiguredAdmin(admin.getUsername(), admin.getName());
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    private boolean isConfiguredAdminCredentials(String username, String password) {
        return MessageDigest.isEqual(
                securityProperties.adminUser().getBytes(StandardCharsets.UTF_8),
                username.getBytes(StandardCharsets.UTF_8))
                && MessageDigest.isEqual(
                securityProperties.adminPassword().getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8));
    }

    private boolean isConfiguredAdmin(String username) {
        return securityProperties.adminUser().equalsIgnoreCase(username);
    }

    private AuthenticatedUser authenticateConfiguredAdmin(String username, String displayName) {
        IssuedToken token = tokens.issue(username, "ADMIN",
                CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
        return new AuthenticatedUser(token.value(), token.expiresAt(), username, displayName,
                "ADMIN", CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
    }

    private AuthenticatedUser authenticateUser(ApplicationUser user) {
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
