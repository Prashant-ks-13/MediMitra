package com.medimitra.consentaccess.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Region;
import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaPatientRepositoryTest} in patient-profile-service — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaConsentRepositoryTest.TestConfig.class)
class JpaConsentRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private ConsentJpaRepository jpaRepository;

    @Test
    void findByIdRoundTripsTheDomainRecordIncludingScopesAndActions() {
        JpaConsentRepository repository = new JpaConsentRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Consent consent = Consent.grant(
                id, UUID.randomUUID(), Region.EU, UUID.randomUUID(), GranteeType.DOCTOR, Set.of(DataScope.RECORDS, DataScope.OBSERVATIONS),
                Set.of(ConsentAction.READ, ConsentAction.WRITE), "visit access", now.plusSeconds(3600), now);
        repository.save(consent);

        Consent found = repository.findById(id).orElseThrow();

        assertEquals(consent.patientId(), found.patientId());
        assertEquals(consent.region(), found.region());
        assertEquals(consent.granteeType(), found.granteeType());
        assertEquals(consent.scopes(), found.scopes());
        assertEquals(consent.actions(), found.actions());
        assertEquals(consent.status(), found.status());
    }

    @Test
    void findByPatientIdReturnsOnlyThatPatientsConsents() {
        JpaConsentRepository repository = new JpaConsentRepository(jpaRepository);
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.now();
        repository.save(Consent.grant(
                UUID.randomUUID(), patientId, Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "purpose", null, now));
        repository.save(Consent.grant(
                UUID.randomUUID(), UUID.randomUUID(), Region.IN, UUID.randomUUID(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "purpose", null, now));

        List<Consent> consents = repository.findByPatientId(patientId);

        assertEquals(1, consents.size());
        assertEquals(patientId, consents.get(0).patientId());
    }

    @Test
    void savingARevokedConsentRoundTripsTheNewStatus() {
        JpaConsentRepository repository = new JpaConsentRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Consent revoked = Consent
                .grant(
                        id, UUID.randomUUID(), Region.US, UUID.randomUUID(), GranteeType.LAB_STAFF, Set.of(DataScope.OBSERVATIONS),
                        Set.of(ConsentAction.READ), "lab result access", null, now)
                .revoke(now.plusSeconds(10));
        repository.save(revoked);

        Consent found = repository.findById(id).orElseThrow();

        assertTrue(found.isRevoked());
    }
}
