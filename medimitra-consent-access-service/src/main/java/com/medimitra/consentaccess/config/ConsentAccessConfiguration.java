package com.medimitra.consentaccess.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.consentaccess.application.AccessDecisionService;
import com.medimitra.consentaccess.application.AccessRule;
import com.medimitra.consentaccess.application.ConsentScopeRule;
import com.medimitra.consentaccess.application.ConsentService;
import com.medimitra.consentaccess.application.SelfAccessRule;
import com.medimitra.consentaccess.application.port.ConsentPolicy;
import com.medimitra.consentaccess.application.port.ConsentRepository;
import com.medimitra.consentaccess.infrastructure.policy.PassThroughConsentPolicy;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** {@code ConsentRepository} itself is not wired here — its JPA adapter is {@code @Repository}-annotated and self-registering (see its Javadoc). */
@Configuration
public class ConsentAccessConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ConsentPolicy consentPolicy() {
        return new PassThroughConsentPolicy();
    }

    @Bean
    public ConsentService consentService(
            ConsentRepository repository,
            PatientOwnershipClient patientOwnershipClient,
            ConsentPolicy policy,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        return new ConsentService(repository, patientOwnershipClient, policy, eventPublisher, clockProvider, idGenerator);
    }

    /**
     * Fixed, explicit order rather than an auto-wired {@code List<AccessRule>} — Spring doesn't
     * guarantee injection order without {@code @Order}, and self-access must run before the
     * consent-scope check (section 11.5's rule chain).
     */
    @Bean
    public AccessDecisionService accessDecisionService(
            ConsentRepository repository, PatientOwnershipClient patientOwnershipClient, ClockProvider clockProvider) {
        List<AccessRule> rules = List.of(new SelfAccessRule(patientOwnershipClient), new ConsentScopeRule());
        return new AccessDecisionService(repository, rules, clockProvider);
    }
}
