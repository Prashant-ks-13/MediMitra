package com.medimitra.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Wires the beans {@link EnableMediMitraSecurity} opts a service into; nothing here is registered otherwise. */
@Configuration
@EnableConfigurationProperties(MediMitraSecurityProperties.class)
public class MediMitraSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ClockProvider clockProvider() {
        return new SystemClockProvider();
    }

    /**
     * Single-instance-correct by default: a service that calls {@code deny()} (e.g. on logout)
     * without overriding this bean must still see that denial take effect, so the default here is
     * a real in-memory implementation, not the always-permissive {@link NoOpTokenDenylist}.
     */
    @Bean
    @ConditionalOnMissingBean
    public TokenDenylist tokenDenylist(ClockProvider clockProvider) {
        return new InMemoryTokenDenylist(clockProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public DpopReplayCache dpopReplayCache(ClockProvider clockProvider) {
        return new InMemoryDpopReplayCache(clockProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public JwkKeySource jwkKeySource(MediMitraSecurityProperties properties) {
        return new JwksKeyCache(URI.create(properties.getJwksUri()), Duration.ofSeconds(properties.getJwksMinRefreshIntervalSeconds()));
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtTokenValidator jwtTokenValidator(
            JwkKeySource jwkKeySource, TokenDenylist tokenDenylist, ClockProvider clockProvider, MediMitraSecurityProperties properties) {
        return new JwtTokenValidator(
                jwkKeySource, tokenDenylist, clockProvider, properties.getIssuer(), properties.getAudience(),
                Duration.ofSeconds(properties.getClockSkewSeconds()));
    }

    @Bean
    @ConditionalOnMissingBean
    public DpopProofVerifier dpopProofVerifier(
            DpopReplayCache dpopReplayCache, ClockProvider clockProvider, MediMitraSecurityProperties properties) {
        return new DpopProofVerifier(dpopReplayCache, clockProvider, Duration.ofSeconds(properties.getDpopFreshnessSeconds()));
    }

    @Bean
    @ConditionalOnMissingBean
    public RegionGuard regionGuard(MediMitraSecurityProperties properties) {
        return new RegionGuard(Region.valueOf(properties.getRegion()));
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtTokenValidator jwtTokenValidator,
            DpopProofVerifier dpopProofVerifier,
            RegionGuard regionGuard,
            ClockProvider clockProvider,
            ObjectMapper objectMapper) {
        return new JwtAuthenticationFilter(jwtTokenValidator, dpopProofVerifier, regionGuard, clockProvider, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public ServiceTokenProvider serviceTokenProvider(
            RestClient.Builder restClientBuilder, ClockProvider clockProvider, MediMitraSecurityProperties properties) {
        MediMitraSecurityProperties.ServiceToken config = properties.getServiceToken();
        return new CachingClientCredentialsServiceTokenProvider(
                restClientBuilder, config.getTokenUri(), config.getClientId(), config.getClientSecret(), clockProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public ConsentClient consentClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, MediMitraSecurityProperties properties) {
        MediMitraSecurityProperties.Consent config = properties.getConsent();
        return new RestConsentClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    @ConditionalOnMissingBean
    public ConsentEnforcementAspect consentEnforcementAspect(ConsentClient consentClient) {
        return new ConsentEnforcementAspect(consentClient);
    }

    @Bean
    @ConditionalOnMissingBean
    public UserDirectoryClient userDirectoryClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, MediMitraSecurityProperties properties) {
        MediMitraSecurityProperties.UserDirectory config = properties.getUserDirectory();
        return new RestUserDirectoryClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    @ConditionalOnMissingBean
    public PatientOwnershipClient patientOwnershipClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, MediMitraSecurityProperties properties) {
        MediMitraSecurityProperties.PatientDirectory config = properties.getPatientDirectory();
        return new RestPatientOwnershipClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    @ConditionalOnMissingBean
    public PaymentVerificationClient paymentVerificationClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, MediMitraSecurityProperties properties) {
        MediMitraSecurityProperties.PaymentVerification config = properties.getPaymentVerification();
        return new RestPaymentVerificationClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }
}
