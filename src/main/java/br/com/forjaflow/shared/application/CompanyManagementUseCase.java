package br.com.forjaflow.shared.application;

import br.com.forjaflow.shared.adapter.inbound.web.dto.CompanyRequest;
import br.com.forjaflow.shared.adapter.outbound.persistence.CompanyRepository;
import br.com.forjaflow.shared.application.dto.CompanyView;
import br.com.forjaflow.shared.domain.Company;
import br.com.forjaflow.catalog.application.port.outbound.SkuSequencePort;
import br.com.forjaflow.quotes.application.port.outbound.QuoteNumberSequencePort;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyManagementUseCase {
    private final CompanyRepository companies;
    private final SkuSequencePort skuSequences;
    private final QuoteNumberSequencePort quoteSequences;

    @Transactional(readOnly = true)
    public List<CompanyView> list() {
        return companies.findAll().stream().map(CompanyManagementUseCase::toView).toList();
    }

    @Transactional(readOnly = true)
    public CompanyView get(UUID id) {
        return toView(findCompany(id));
    }

    @Transactional
    public CompanyView create(CompanyRequest request) {
        Company company = new Company(request.name(), request.segment());
        company.update(request.name(), request.segment(), !Boolean.FALSE.equals(request.active()),
                request.logoAssetId(), request.email(), request.whatsapp(), request.instagram(),
                request.paymentConditions(), request.defaultDeliveryDays(), request.quoteValidityDays());
        Company saved = companies.saveAndFlush(company);
        skuSequences.initializeForCompany(saved.getId());
        quoteSequences.initializeForCompany(saved.getId());
        return toView(saved);
    }

    @Transactional
    public CompanyView update(UUID id, CompanyRequest request) {
        Company company = findCompany(id);
        company.update(request.name(), request.segment(),
                request.active() == null ? company.isActive() : request.active(),
                request.logoAssetId(), request.email(), request.whatsapp(), request.instagram(),
                request.paymentConditions(), request.defaultDeliveryDays(), request.quoteValidityDays());
        return toView(company);
    }

    @Transactional
    public CompanyView updateLogo(UUID id, byte[] data, String contentType) {
        Company company = findCompany(id);
        company.updateLogo(data, contentType);
        return toView(company);
    }

    @Transactional
    public void delete(UUID id) {
        Company company = findCompany(id);
        companies.delete(company);
    }

    @Transactional(readOnly = true)
    public Company findCompany(UUID id) {
        return companies.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Empresa não encontrada."));
    }

    public static CompanyView toView(Company company) {
        return new CompanyView(company.getId(), company.getName(), company.getSegment(),
                company.isActive(), company.getSegment().availableFeatures(), company.getLogoAssetId(),
                company.getEmail(), company.getWhatsapp(), company.getInstagram(), company.getPaymentConditions(),
                company.getDefaultDeliveryDays(), company.getQuoteValidityDays(),
                company.getLogoData() != null || company.getLogoAssetId() != null);
    }
}
