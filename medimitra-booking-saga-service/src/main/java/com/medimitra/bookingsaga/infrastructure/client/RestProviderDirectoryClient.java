package com.medimitra.bookingsaga.infrastructure.client;

import com.medimitra.bookingsaga.application.port.ProviderDirectoryClient;
import com.medimitra.common.core.Money;
import com.medimitra.common.security.ServiceTokenProvider;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Calls Provider Directory's {@code GET /doctors/{id}} directly (never its database),
 * authenticating with a service-to-service token (README section 8.5), same shape as
 * {@code RestPaymentVerificationClient} in {@code common-security}. A 404 (doctor not found) is
 * treated the same as "no fee set" — fails over to the caller's own placeholder rather than
 * blocking the saga on a lookup that may simply be racing the doctor's own record creation.
 */
public class RestProviderDirectoryClient implements ProviderDirectoryClient {

    private record DoctorResponseBody(Long consultationFeeMinor, String consultationFeeCurrency) {
    }

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;
    private final String audience;

    public RestProviderDirectoryClient(
            RestClient.Builder restClientBuilder, String baseUrl, ServiceTokenProvider serviceTokenProvider, String audience) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.restClient = restClientBuilder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.serviceTokenProvider = serviceTokenProvider;
        this.audience = audience;
    }

    @Override
    public Optional<Money> findConsultationFee(UUID doctorId) {
        try {
            String token = serviceTokenProvider.acquireToken(audience);
            DoctorResponseBody response = restClient
                    .get()
                    .uri("/api/v1/doctors/{id}", doctorId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(DoctorResponseBody.class);
            if (response == null || response.consultationFeeMinor() == null || response.consultationFeeCurrency() == null) {
                return Optional.empty();
            }
            return Optional.of(new Money(response.consultationFeeMinor(), response.consultationFeeCurrency()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
