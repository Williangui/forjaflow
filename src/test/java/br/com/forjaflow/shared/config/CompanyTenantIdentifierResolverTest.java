package br.com.forjaflow.shared.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CompanyTenantIdentifierResolverTest {
    private final CompanyTenantIdentifierResolver resolver = new CompanyTenantIdentifierResolver();

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void defaultsExistingDataToDefaultCompanyWhenNoJwtIsPresent() {
        assertThat(resolver.resolveCurrentTenantIdentifier())
                .isEqualTo(CompanyTenantIdentifierResolver.DEFAULT_COMPANY_ID);
    }

    @Test
    void resolvesCompanyFromAuthenticatedToken() {
        UUID companyId = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("sub", "operator").claim("companyId", companyId.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(resolver.resolveCurrentTenantIdentifier()).isEqualTo(companyId);
    }
}
