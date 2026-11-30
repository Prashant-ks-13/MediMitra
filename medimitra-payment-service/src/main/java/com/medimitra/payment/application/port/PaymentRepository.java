package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import java.util.Optional;
import java.util.UUID;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface PaymentRepository {

    Optional<Payment> findById(UUID id);

    /** README section 10.1/10.4: whether a live (non-terminal) payment already exists for this booking. */
    boolean existsActiveForBooking(BookingType bookingType, UUID bookingId);

    void save(Payment payment);
}
