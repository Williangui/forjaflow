package br.com.forjaflow.shared.domain;

import java.util.Set;

public enum CompanySegment {
    IMPRESSAO_3D,
    PERSONALIZADOS;

    public Set<CompanyFeature> availableFeatures() {
        return switch (this) {
            case IMPRESSAO_3D -> Set.of(
                    CompanyFeature.CATALOGO,
                    CompanyFeature.ESTOQUE,
                    CompanyFeature.PRODUCAO,
                    CompanyFeature.MARKETPLACE,
                    CompanyFeature.FINANCEIRO);
            case PERSONALIZADOS -> Set.of(
                    CompanyFeature.CATALOGO,
                    CompanyFeature.PEDIDOS,
                    CompanyFeature.FINANCEIRO);
        };
    }
}
