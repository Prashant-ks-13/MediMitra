package com.medimitra.laborder.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.common.security.ServiceTokenProvider;
import com.medimitra.laborder.application.LabOrderService;
import com.medimitra.laborder.application.ResultPublishingService;
import com.medimitra.laborder.application.port.LabCatalogueClient;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.application.port.LabSigningKeyClient;
import com.medimitra.laborder.application.port.ResultSignatureVerifier;
import com.medimitra.laborder.infrastructure.client.RestLabCatalogueClient;
import com.medimitra.laborder.infrastructure.client.RestLabSigningKeyClient;
import com.medimitra.laborder.infrastructure.crypto.RsaEcResultSignatureVerifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** {@code LabOrderRepository} itself is not wired here — its JPA adapter is {@code @Repository}-annotated and self-registering (see its Javadoc). */
@Configuration
@EnableConfigurationProperties(LabOrderProperties.class)
public class LabOrderConfiguration {

    @Bean
    public LabCatalogueClient labCatalogueClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, LabOrderProperties properties) {
        LabOrderProperties.ProviderDirectory config = properties.getProviderDirectory();
        return new RestLabCatalogueClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public LabOrderService labOrderService(
            LabOrderRepository repository,
            LabCatalogueClient catalogueClient,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            PaymentVerificationClient paymentVerificationClient) {
        return new LabOrderService(repository, catalogueClient, eventPublisher, clockProvider, idGenerator, paymentVerificationClient);
    }

    @Bean
    public LabSigningKeyClient labSigningKeyClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, LabOrderProperties properties) {
        LabOrderProperties.ProviderDirectory config = properties.getProviderDirectory();
        return new RestLabSigningKeyClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public ResultSignatureVerifier resultSignatureVerifier() {
        return new RsaEcResultSignatureVerifier();
    }

    @Bean
    public ResultPublishingService resultPublishingService(
            LabOrderRepository repository,
            LabSigningKeyClient signingKeyClient,
            ResultSignatureVerifier verifier,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        return new ResultPublishingService(repository, signingKeyClient, verifier, eventPublisher, clockProvider, idGenerator);
    }
}
