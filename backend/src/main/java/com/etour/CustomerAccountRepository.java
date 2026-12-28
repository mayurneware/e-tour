package com.etour;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

interface CustomerAccountRepository extends JpaRepository<CustomerAccount, String> {
    Optional<CustomerAccount> findByEmail(String email);
}
