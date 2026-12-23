package br.com.forjaflow.catalog.domain;

public enum CatalogSegment {
    IMPRESSAO_3D("3D"),
    PERSONALIZADOS("PER");

    private final String skuPrefix;

    CatalogSegment(String skuPrefix) {
        this.skuPrefix = skuPrefix;
    }

    public String getSkuPrefix() {
        return skuPrefix;
    }
}
