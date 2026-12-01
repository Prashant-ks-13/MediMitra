package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.ProviderType;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface PaymentRepository {

    Optional<Payment> findById(UUID id);

    /** README section 10.1/10.4: whether a live (non-terminal) payment already exists for this booking. */
    boolean existsActiveForBooking(BookingType bookingType, UUID bookingId);

    /** Used by webhook processing to find which of our payments a provider's event is about. */
    Optional<Payment> findByProviderAndProviderPaymentId(ProviderType provider, String providerPaymentId);

    void save(Payment payment);
}
