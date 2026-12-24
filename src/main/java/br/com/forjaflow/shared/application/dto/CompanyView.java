package br.com.forjaflow.shared.application.dto;

import br.com.forjaflow.shared.domain.CompanyFeature;
import br.com.forjaflow.shared.domain.CompanySegment;

import java.util.Set;
import java.util.UUID;

public record CompanyView(UUID id, String name, CompanySegment segment, boolean active,
                          Set<CompanyFeature> availableFeatures, UUID logoAssetId, String email,
                          String whatsapp, String instagram, String paymentConditions,
                          int defaultDeliveryDays, int quoteValidityDays, boolean hasLogo) {
}
