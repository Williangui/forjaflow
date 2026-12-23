package br.com.forjaflow.shared.config;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

public class CompanyTenantIdentifierResolver implements CurrentTenantIdentifierResolver<UUID> {
    public static final UUID DEFAULT_COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            String companyId = jwt.getToken().getClaimAsString("companyId");
            if (companyId != null) {
                try {
                    return UUID.fromString(companyId);
                } catch (IllegalArgumentException exception) {
                    throw new IllegalStateException("Token contém identificador de empresa inválido.", exception);
                }
            }
        }
        return DEFAULT_COMPANY_ID;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
