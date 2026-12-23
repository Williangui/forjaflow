package br.com.forjaflow.shared.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CompanySegmentTest {
    @Test
    void impression3dProvidesProductionFeatures() {
        assertThat(CompanySegment.IMPRESSAO_3D.availableFeatures())
                .contains(CompanyFeature.PRODUCAO, CompanyFeature.ESTOQUE, CompanyFeature.MARKETPLACE)
                .doesNotContain(CompanyFeature.PEDIDOS);
    }

    @Test
    void personalizedSegmentProvidesOrderFeaturesButNotPrinterProduction() {
        assertThat(CompanySegment.PERSONALIZADOS.availableFeatures())
                .contains(CompanyFeature.PEDIDOS, CompanyFeature.CATALOGO)
                .doesNotContain(CompanyFeature.PRODUCAO, CompanyFeature.ESTOQUE);
    }
}
