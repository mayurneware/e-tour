package com.etour;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customer_accounts")
class CustomerAccount {
    @Id @Column(length = 255)
    String subject;
    @Column(nullable = false)
    Instant createdAt;
    @Column(unique = true, length = 254)
    String email;
    @Column(length = 100)
    String displayName;
    @Column(length = 100)
    String passwordHash;

    protected CustomerAccount() {}

    CustomerAccount(String subject, String email, String displayName, String passwordHash) {
        this.subject = subject;
        this.createdAt = Instant.now();
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
    }
}
