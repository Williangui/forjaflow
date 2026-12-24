package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.adapter.inbound.web.dto.CreateUserRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateProfileRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateUserCompaniesRequest;
import br.com.forjaflow.shared.adapter.inbound.web.dto.UpdateUserRoleRequest;
import br.com.forjaflow.shared.adapter.outbound.persistence.CompanyRepository;
import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import br.com.forjaflow.shared.application.dto.UserView;
import br.com.forjaflow.shared.domain.ApplicationUser;
import br.com.forjaflow.shared.domain.Company;
import br.com.forjaflow.shared.domain.UserRole;
import br.com.forjaflow.shared.config.CompanyTenantIdentifierResolver;
import br.com.forjaflow.shared.config.SecurityProperties;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserManagementUseCase {
    private final ApplicationUserRepository users;
    private final CompanyRepository companies;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties securityProperties;

    @Transactional(readOnly = true)
    public List<UserView> list() {
        return users.findAll().stream()
                .filter(user -> !isConfiguredAdmin(user.getUsername()))
                .map(UserManagementUseCase::toView)
                .toList();
    }

    @Transactional
    public UserView create(CreateUserRequest request) {
        String username = request.username().trim();
        if (isConfiguredAdmin(username)) {
            throw new IllegalArgumentException("Este nome de usuário é reservado para o administrador principal.");
        }
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Já existe um usuário com este nome de usuário.");
        }
        UserRole role = request.role() == null ? UserRole.OPERATOR : request.role();
        ApplicationUser user = new ApplicationUser(request.name().trim(), username,
                passwordEncoder.encode(request.password()), role);
        user.setCompanies(resolveCompanies(request.companyIds()));
        return toView(users.save(user));
    }

    @Transactional
    public UserView updateCompanies(UUID userId, UpdateUserCompaniesRequest request) {
        ApplicationUser user = users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));
        ensureNotConfiguredAdmin(user);
        user.setCompanies(resolveCompanies(request.companyIds()));
        return toView(user);
    }

    @Transactional
    public UserView updateRole(UUID userId, UpdateUserRoleRequest request) {
        ApplicationUser user = users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));
        ensureNotConfiguredAdmin(user);
        user.setRole(request.role());
        return toView(user);
    }

    @Transactional
    public void delete(UUID userId) {
        ApplicationUser user = users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));
        ensureNotConfiguredAdmin(user);
        users.delete(user);
    }

    @Transactional
    public UserView getProfile(String username) {
        ApplicationUser user = users.findByUsernameIgnoreCase(username)
                .orElseGet(() -> {
                    if (!isConfiguredAdmin(username)) {
                        throw new EntityNotFoundException("Usuário não encontrado.");
                    }
                    return createConfiguredAdmin();
                });
        return toView(user);
    }

    @Transactional
    public UserView updateProfile(String username, UpdateProfileRequest request) {
        ApplicationUser user = users.findByUsernameIgnoreCase(username)
                .orElseGet(() -> {
                    if (!isConfiguredAdmin(username)) {
                        throw new EntityNotFoundException("Usuário não encontrado.");
                    }
                    return createConfiguredAdmin();
                });
        user.setName(request.name().trim());
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 12) {
                throw new IllegalArgumentException("A nova senha deve ter pelo menos 12 caracteres.");
            }
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new IllegalArgumentException("A senha atual está incorreta.");
            }
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        return toView(user);
    }

    private ApplicationUser createConfiguredAdmin() {
        return users.save(new ApplicationUser(
                securityProperties.adminUser(),
                securityProperties.adminUser(),
                passwordEncoder.encode(securityProperties.adminPassword()),
                UserRole.ADMIN));
    }

    private boolean isConfiguredAdmin(String username) {
        return securityProperties.adminUser().equalsIgnoreCase(username);
    }

    private void ensureNotConfiguredAdmin(ApplicationUser user) {
        if (isConfiguredAdmin(user.getUsername())) {
            throw new IllegalArgumentException("Não é permitido alterar o perfil ou excluir o administrador principal.");
        }
    }

    private Set<Company> resolveCompanies(Set<UUID> companyIds) {
        Set<UUID> requestedIds = companyIds == null || companyIds.isEmpty()
                ? Set.of(CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID)
                : companyIds;
        List<Company> found = companies.findAllById(requestedIds);
        if (found.size() != requestedIds.size()) {
            throw new EntityNotFoundException("Uma ou mais empresas não foram encontradas.");
        }
        return new LinkedHashSet<>(found);
    }

    private static UserView toView(ApplicationUser user) {
        return new UserView(user.getId(), user.getName(), user.getUsername(),
                user.getRole().name(), user.isActive(),
                user.getCompanies().stream().map(Company::getId).collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }
}
