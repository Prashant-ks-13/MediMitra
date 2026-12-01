package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface PaymentRepository {

    Optional<Payment> findById(UUID id);

    /** README section 10.1/10.4: whether a live (non-terminal) payment already exists for this booking. */
    boolean existsActiveForBooking(BookingType bookingType, UUID bookingId);

    /** Used by webhook processing to find which of our payments a provider's event is about. */
    Optional<Payment> findByProviderAndProviderPaymentId(ProviderType provider, String providerPaymentId);

    /** README section 10.9: payments stuck {@code PENDING}/{@code AUTHORIZED} since before {@code updatedBefore} — what {@code ReconciliationJob} re-queries the provider for. */
    List<Payment> findStalePending(Instant updatedBefore);

    void save(Payment payment);
}
