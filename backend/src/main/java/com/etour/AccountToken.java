package com.etour;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "account_tokens", indexes = @Index(name = "idx_account_tokens_expiry", columnList = "expires_at"))
class AccountToken {
    @Id @Column(length = 64)
    String digest;
    @ManyToOne(optional = false)
    @JoinColumn(name = "account_subject", nullable = false)
    CustomerAccount account;
    @Column(name = "expires_at", nullable = false)
    Instant expiresAt;

    protected AccountToken() {}

    AccountToken(String digest, CustomerAccount account, Instant expiresAt) {
        this.digest = digest;
        this.account = account;
        this.expiresAt = expiresAt;
    }
}
