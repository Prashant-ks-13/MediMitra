package com.medimitra.payment.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaLedgerRepository} should talk to Spring Data directly. */
interface LedgerJpaRepository extends JpaRepository<LedgerJpaEntity, Long> {

    Optional<LedgerJpaEntity> findFirstByOrderBySequenceNoDesc();
}
