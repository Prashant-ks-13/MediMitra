package com.medimitra.laborder.infrastructure.client;

import com.medimitra.common.core.Money;
import com.medimitra.common.security.ServiceTokenProvider;
import com.medimitra.laborder.application.port.LabCatalogueClient;
import com.medimitra.laborder.application.port.LabCatalogueItem;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Calls Provider Directory's {@code GET /lab-tests?labId=} directly (never its database),
 * authenticating with a service-to-service token (README section 8.5), same shape as
 * {@code RestPaymentVerificationClient} in {@code common-security}.
 */
public class RestLabCatalogueClient implements LabCatalogueClient {

    private record LabTestItemResponseBody(String code, String name, long priceAmountMinor, String priceCurrency) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestLabCatalogueClient(RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public List<LabCatalogueItem> findCatalogue(UUID labId) {
        String token = serviceTokenProvider.acquireToken(audience);
        List<LabTestItemResponseBody> response = restClient
                .get()
                .uri("/api/v1/lab-tests?labId={labId}", labId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(new ParameterizedTypeReference<List<LabTestItemResponseBody>>() {
                });
        if (response == null) {
            return List.of();
        }
        return response.stream().map(item -> new LabCatalogueItem(item.code(), item.name(), new Money(item.priceAmountMinor(), item.priceCurrency()))).toList();
    }
}
