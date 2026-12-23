package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import br.com.forjaflow.shared.adapter.outbound.persistence.CompanyRepository;
import br.com.forjaflow.shared.application.dto.AuthenticatedUser;
import br.com.forjaflow.shared.application.dto.CompanyView;
import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.domain.Company;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyAccessUseCase {
    private final CompanyRepository companies;
    private final ApplicationUserRepository users;
    private final JwtTokenService tokens;

    @Transactional(readOnly = true)
    public List<CompanyView> availableTo(String username, String role) {
        if ("ADMIN".equals(role)) {
            return companies.findAll().stream().map(CompanyManagementUseCase::toView).toList();
        }
        var user = users.findWithCompaniesByUsernameIgnoreCase(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));
        return user.getCompanies().stream().map(CompanyManagementUseCase::toView).toList();
    }

    @Transactional
    public AuthenticatedUser select(String username, String role, UUID companyId) {
        Company company = companies.findById(companyId)
                .filter(Company::isActive)
                .orElseThrow(() -> new EntityNotFoundException("Empresa não encontrada ou inativa."));
        String displayName = username;
        if (!"ADMIN".equals(role)) {
            var user = users.findWithCompaniesByUsernameIgnoreCase(username)
                    .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado."));
            boolean linked = user.getCompanies().stream().anyMatch(linkedCompany ->
                    linkedCompany.getId().equals(companyId) && linkedCompany.isActive());
            if (!linked) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Usuário não está vinculado a esta empresa.");
            }
            displayName = user.getName();
        }
        IssuedToken token = tokens.issue(username, role, company.getId());
        return new AuthenticatedUser(token.value(), token.expiresAt(), username,
                displayName, role, company.getId());
    }

    @Transactional(readOnly = true)
    public CompanyView current(UUID companyId) {
        Company company = companies.findById(companyId)
                .orElseThrow(() -> new EntityNotFoundException("Empresa não encontrada."));
        return CompanyManagementUseCase.toView(company);
    }
}
