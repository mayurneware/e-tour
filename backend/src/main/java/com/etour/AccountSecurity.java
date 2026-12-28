package com.etour;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
class AccountSecurity {
    private final Set<String> admins;

    AccountSecurity(@Value("${ETOUR_ADMIN_SUBJECTS:}") String subjects) {
        admins = Arrays.stream(subjects.split(",")).map(String::strip)
                .filter(subject -> !subject.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AccountIdentity account
                && admins.contains(account.subject());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, AccountTokens tokens) throws Exception {
        http.sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Credentials are supplied explicitly in the Authorization header. Session cookies are ignored.
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new BearerFilter(tokens), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.GET, "/api/tours", "/api/tours/*", "/api/destinations", "/api/session").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/signin", "/api/signup").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").access((auth, context) -> new AuthorizationDecision(isAdmin(auth.get())))
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, auth) -> {
                    response.setHeader("WWW-Authenticate", "Bearer");
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                }));
        return http.build();
    }

    private static final class BearerFilter extends OncePerRequestFilter {
        private final AccountTokens tokens;

        private BearerFilter(AccountTokens tokens) {
            this.tokens = tokens;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            tokens.identify(request.getHeader("Authorization")).ifPresent(identity -> {
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(identity, null, List.of()));
                SecurityContextHolder.setContext(context);
            });
            chain.doFilter(request, response);
        }
    }
}
