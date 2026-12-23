package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.adapter.outbound.persistence.ApplicationUserRepository;
import br.com.forjaflow.shared.adapter.outbound.persistence.CompanyRepository;
import br.com.forjaflow.shared.config.IssuedToken;
import br.com.forjaflow.shared.config.JwtTokenService;
import br.com.forjaflow.shared.domain.ApplicationUser;
import br.com.forjaflow.shared.domain.Company;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompanyAccessUseCaseTest {
    @Test
    void onlyIssuesSelectedTenantTokenForLinkedCompany() {
        UUID companyId = UUID.randomUUID();
        Company company = mock(Company.class);
        when(company.getId()).thenReturn(companyId);
        when(company.isActive()).thenReturn(true);
        ApplicationUser user = mock(ApplicationUser.class);
        when(user.getCompanies()).thenReturn(Set.of(company));
        CompanyRepository companies = mock(CompanyRepository.class);
        when(companies.findById(companyId)).thenReturn(Optional.of(company));
        ApplicationUserRepository users = mock(ApplicationUserRepository.class);
        when(users.findWithCompaniesByUsernameIgnoreCase("operator")).thenReturn(Optional.of(user));
        JwtTokenService tokens = mock(JwtTokenService.class);
        when(tokens.issue("operator", "OPERATOR", companyId))
                .thenReturn(new IssuedToken("issued", Instant.now().plusSeconds(60)));

        CompanyAccessUseCase access = new CompanyAccessUseCase(companies, users, tokens);

        access.select("operator", "OPERATOR", companyId);

        verify(tokens).issue("operator", "OPERATOR", companyId);
    }

    @Test
    void rejectsCompanyNotLinkedToUser() {
        UUID companyId = UUID.randomUUID();
        Company company = mock(Company.class);
        when(company.getId()).thenReturn(companyId);
        when(company.isActive()).thenReturn(true);
        ApplicationUser user = mock(ApplicationUser.class);
        when(user.getCompanies()).thenReturn(Set.of());
        CompanyRepository companies = mock(CompanyRepository.class);
        when(companies.findById(companyId)).thenReturn(Optional.of(company));
        ApplicationUserRepository users = mock(ApplicationUserRepository.class);
        when(users.findWithCompaniesByUsernameIgnoreCase("operator")).thenReturn(Optional.of(user));
        JwtTokenService tokens = mock(JwtTokenService.class);

        CompanyAccessUseCase access = new CompanyAccessUseCase(companies, users, tokens);

        assertThatThrownBy(() -> access.select("operator", "OPERATOR", companyId))
                .isInstanceOf(ResponseStatusException.class);
        verify(tokens, never()).issue("operator", "OPERATOR", companyId);
    }
}
