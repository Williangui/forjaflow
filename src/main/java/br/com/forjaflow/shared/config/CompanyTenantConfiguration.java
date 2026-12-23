package br.com.forjaflow.shared.config;

import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CompanyTenantConfiguration {
    @Bean
    CompanyTenantIdentifierResolver companyTenantIdentifierResolver() {
        return new CompanyTenantIdentifierResolver();
    }

    @Bean
    HibernatePropertiesCustomizer tenantIdentifierCustomizer(
            CompanyTenantIdentifierResolver resolver) {
        return properties -> properties.put("hibernate.tenant_identifier_resolver", resolver);
    }
}
