package com.medimitra.payment.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaRefundRepository} should talk to Spring Data directly. */
interface RefundJpaRepository extends JpaRepository<RefundJpaEntity, UUID> {

    boolean existsByPaymentIdAndReasonRef(UUID paymentId, String reasonRef);

    List<RefundJpaEntity> findByStatusAndUpdatedAtBefore(String status, Instant updatedBefore);
}
