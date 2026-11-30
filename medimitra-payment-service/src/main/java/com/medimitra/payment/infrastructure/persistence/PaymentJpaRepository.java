package com.medimitra.payment.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaPaymentRepository} should talk to Spring Data directly. */
interface PaymentJpaRepository extends JpaRepository<PaymentJpaEntity, UUID> {

    boolean existsByBookingTypeAndBookingIdAndStatusIn(String bookingType, UUID bookingId, List<String> statuses);
}
