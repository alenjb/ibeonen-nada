package com.ibeonennada.nada.credential;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "lottery_credentials")
public class LotteryCredential {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private byte[] ciphertext;

    @Column(nullable = false)
    private byte[] iv;

    @Column(name = "key_version", nullable = false)
    private int keyVersion;

    @Column(name = "consented_at", nullable = false)
    private Instant consentedAt;

    protected LotteryCredential() {}

    public LotteryCredential(Long userId, CredentialCipher.Encrypted encrypted, Instant consentedAt) {
        this.userId = userId;
        this.ciphertext = encrypted.ciphertext();
        this.iv = encrypted.iv();
        this.keyVersion = encrypted.keyVersion();
        this.consentedAt = consentedAt;
    }

    public Long getUserId() { return userId; }
    public CredentialCipher.Encrypted getEncrypted() {
        return new CredentialCipher.Encrypted(ciphertext, iv, keyVersion);
    }
    public Instant getConsentedAt() { return consentedAt; }
}
