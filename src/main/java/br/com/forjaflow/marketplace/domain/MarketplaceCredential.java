package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.persistence.UpdatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "marketplace_credentials")
public class MarketplaceCredential extends UpdatedEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false, unique = true)
    private SalesChannel channel;
    @Column(name = "account_name", nullable = false, length = 160)
    private String accountName;
    @Column(name = "client_id", length = 300)
    private String clientId;
    @Column(name = "client_secret_ciphertext", columnDefinition = "TEXT")
    private String clientSecretCiphertext;
    @Column(name = "access_token_ciphertext", columnDefinition = "TEXT")
    private String accessTokenCiphertext;
    @Column(name = "refresh_token_ciphertext", columnDefinition = "TEXT")
    private String refreshTokenCiphertext;
    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;

    protected MarketplaceCredential() {
    }

    public MarketplaceCredential(SalesChannel channel, String accountName) {
        this.channel = channel;
        this.accountName = accountName;
    }

}
