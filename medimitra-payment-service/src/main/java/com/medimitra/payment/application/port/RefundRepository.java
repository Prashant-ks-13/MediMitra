package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.Refund;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface RefundRepository {

    Optional<Refund> findById(UUID id);

    /** README section 10.1/10.4: {@code UNIQUE(payment_id, reason_ref)} — each refund issued once. */
    boolean existsByPaymentIdAndReasonRef(UUID paymentId, String reasonRef);

    void save(Refund refund);
}
