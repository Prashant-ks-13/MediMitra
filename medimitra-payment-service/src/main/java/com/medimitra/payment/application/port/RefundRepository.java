package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.Refund;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface RefundRepository {

    Optional<Refund> findById(UUID id);

    /** README section 10.1/10.4: {@code UNIQUE(payment_id, reason_ref)} — each refund issued once. */
    boolean existsByPaymentIdAndReasonRef(UUID paymentId, String reasonRef);

    /** README section 10.9: refunds stuck {@code SUBMITTED} since before {@code updatedBefore} — what {@code ReconciliationJob} re-queries the provider for. */
    List<Refund> findStaleSubmitted(Instant updatedBefore);

    void save(Refund refund);
}
