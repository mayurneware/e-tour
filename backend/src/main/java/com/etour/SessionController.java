package com.etour;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@RestController
class SessionController {
    private final AccountSecurity security;
    private final CustomerAccountRepository customers;
    private final PasswordEncoder passwords;
    private final AccountTokens tokens;
    private final String dummyHash;

    SessionController(AccountSecurity security, CustomerAccountRepository customers, PasswordEncoder passwords,
                      AccountTokens tokens) {
        this.security = security;
        this.customers = customers;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @GetMapping("/api/session")
    Session session(Authentication auth, @AuthenticationPrincipal AccountIdentity account) {
        return new Session(account != null, account == null ? null : account.name(),
                account == null ? null : account.email(), account == null ? null : account.subject(),
                security.isAdmin(auth));
    }

    @PostMapping("/api/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AccountTokens.Issued signup(@Valid @RequestBody Signup input, HttpServletRequest request) {
        requireSignedOut(request);
        validatePasswordLength(input.password());
        String email = normalize(input.email());
        var account = new CustomerAccount(UUID.randomUUID().toString(), email, input.name().strip(),
                passwords.encode(input.password()));
        try {
            customers.saveAndFlush(account);
        } catch (DataIntegrityViolationException duplicate) {
            if (customers.findByEmail(email).isEmpty()) throw duplicate;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses this email");
        }
        return tokens.issue(account);
    }

    @PostMapping("/api/signin")
    AccountTokens.Issued signin(@Valid @RequestBody Credentials input, HttpServletRequest request) {
        requireSignedOut(request);
        validatePasswordLength(input.password());
        var account = customers.findByEmail(normalize(input.email())).orElse(null);
        String hash = account == null || account.passwordHash == null ? dummyHash : account.passwordHash;
        if (!passwords.matches(input.password(), hash) || account == null || account.passwordHash == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        }
        return tokens.issue(account);
    }

    @PostMapping("/api/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader("Authorization") String authorization) {
        tokens.revoke(authorization);
    }

    private static void requireSignedOut(HttpServletRequest request) {
        if (request.getUserPrincipal() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Sign out before switching accounts");
        }
    }

    private static void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must fit within 72 UTF-8 bytes");
        }
    }

    private static String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    record Signup(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 254) String email,
                  @NotBlank @Size(min = 12, max = 72) String password) {}
    record Credentials(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {}
    record Session(boolean signedIn, String name, String email, String accountId, boolean admin) {}
}
