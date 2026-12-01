package com.medimitra.payment.api;

import com.medimitra.payment.application.WebhookService;
import com.medimitra.payment.domain.ProviderType;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/payments/webhooks/{provider}} — public, both at the gateway and in this
 * service's own {@code SecurityConfig} (see its Javadoc for why). Always responds {@code 200} so
 * the provider doesn't keep retrying a webhook this service has already understood, even one it
 * chose to ignore (unknown reference, already-terminal payment) — see {@code WebhookService}.
 */
@RestController
@RequestMapping("/api/v1/payments/webhooks")
public class WebhookController {

    private final WebhookService service;

    public WebhookController(WebhookService service) {
        this.service = service;
    }

    @PostMapping("/{provider}")
    @ResponseStatus(HttpStatus.OK)
    public void receive(@PathVariable String provider, @RequestBody String rawBody, @RequestHeader Map<String, String> headers) {
        service.handle(ProviderType.valueOf(provider.toUpperCase()), rawBody, headers);
    }
}
