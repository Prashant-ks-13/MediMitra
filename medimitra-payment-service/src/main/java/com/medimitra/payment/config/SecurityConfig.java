package com.medimitra.payment.config;

import com.medimitra.common.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Every endpoint except the provider webhooks requires a valid token — zero trust (section 3.1).
 * Payment has no {@code @RequiresConsent} anywhere: it never looks up who a patient is, only the
 * booking reference it's handed (section 3.2 — talk only to direct collaborators).
 * {@code /payments/webhooks/**} is permitted here even though the gateway's own edge route also
 * marks it public, same reasoning as identity-access-service's {@code SecurityConfig}: this
 * service's own check is the real, zero-trust enforcement point — providers authenticate via
 * signature (checked inside {@code WebhookService}), not a JWT they can't present.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/payments/webhooks/**", "/actuator/health")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
