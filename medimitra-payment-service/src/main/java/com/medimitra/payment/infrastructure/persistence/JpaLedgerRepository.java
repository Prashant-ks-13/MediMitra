package com.medimitra.payment.infrastructure.persistence;

import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.domain.LedgerEntry;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link LedgerEntry} and the package-private JPA
 * entity. Self-registering via {@code @Repository} — see {@code JpaPaymentRepository}'s Javadoc
 * for why.
 */
@Repository
public class JpaLedgerRepository implements LedgerRepository {

    private final LedgerJpaRepository jpaRepository;

    public JpaLedgerRepository(LedgerJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<String> findLastHash() {
        return jpaRepository.findFirstByOrderBySequenceNoDesc().map(LedgerJpaEntity::getHash);
    }

    @Override
    public void save(LedgerEntry entry) {
        jpaRepository.save(new LedgerJpaEntity(
                entry.id(), entry.account(), entry.debitMinor(), entry.creditMinor(), entry.currency(), entry.referenceId(),
                entry.referenceType(), entry.prevHash(), entry.hash(), entry.createdAt()));
    }
}
