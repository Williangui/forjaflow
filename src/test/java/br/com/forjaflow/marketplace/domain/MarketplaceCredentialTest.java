package br.com.forjaflow.marketplace.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MarketplaceCredentialTest {
    @Test
    void createsCredentialForChannel() {
        MarketplaceCredential credential = new MarketplaceCredential(
                new SalesChannel("SHOP", "Online shop", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                "Store account");

        assertThat(credential).isNotNull();
    }
}
