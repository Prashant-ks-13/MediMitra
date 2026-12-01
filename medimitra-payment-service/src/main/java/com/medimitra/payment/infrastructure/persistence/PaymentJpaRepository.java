package com.medimitra.payment.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaPaymentRepository} should talk to Spring Data directly. */
interface PaymentJpaRepository extends JpaRepository<PaymentJpaEntity, UUID> {

    boolean existsByBookingTypeAndBookingIdAndStatusIn(String bookingType, UUID bookingId, List<String> statuses);

    Optional<PaymentJpaEntity> findByProviderAndProviderPaymentId(String provider, String providerPaymentId);

    List<PaymentJpaEntity> findByStatusInAndUpdatedAtBefore(List<String> statuses, Instant updatedBefore);
}
