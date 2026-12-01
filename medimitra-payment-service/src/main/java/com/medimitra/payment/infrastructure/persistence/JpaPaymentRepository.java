package com.medimitra.payment.infrastructure.persistence;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.payment.application.port.PaymentRepository;
import com.medimitra.payment.domain.BookingRef;
import com.medimitra.payment.domain.BookingType;
import com.medimitra.payment.domain.Payment;
import com.medimitra.payment.domain.PaymentStatus;
import com.medimitra.payment.domain.ProviderType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Payment} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link PaymentJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaPaymentRepository implements PaymentRepository {

    /** README section 10.1/10.4's unique-index definition, mirrored here for the application-level pre-check. */
    private static final List<String> ACTIVE_STATUSES = List.of(
            PaymentStatus.CREATED.name(), PaymentStatus.PENDING.name(), PaymentStatus.AUTHORIZED.name(), PaymentStatus.CAPTURED.name(),
            PaymentStatus.PARTIALLY_REFUNDED.name());

    private final PaymentJpaRepository jpaRepository;

    public JpaPaymentRepository(PaymentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaPaymentRepository::toDomain);
    }

    @Override
    public boolean existsActiveForBooking(BookingType bookingType, UUID bookingId) {
        return jpaRepository.existsByBookingTypeAndBookingIdAndStatusIn(bookingType.name(), bookingId, ACTIVE_STATUSES);
    }

    @Override
    public Optional<Payment> findByProviderAndProviderPaymentId(ProviderType provider, String providerPaymentId) {
        return jpaRepository.findByProviderAndProviderPaymentId(provider.name(), providerPaymentId).map(JpaPaymentRepository::toDomain);
    }

    @Override
    public List<Payment> findStalePending(Instant updatedBefore) {
        List<String> statuses = List.of(PaymentStatus.PENDING.name(), PaymentStatus.AUTHORIZED.name());
        return jpaRepository.findByStatusInAndUpdatedAtBefore(statuses, updatedBefore).stream().map(JpaPaymentRepository::toDomain).toList();
    }

    @Override
    public void save(Payment payment) {
        jpaRepository.save(new PaymentJpaEntity(
                payment.id(), payment.booking().type().name(), payment.booking().id(), payment.amount().amountMinor(),
                payment.amount().currency(), payment.capturedMinor(), payment.refundedMinor(), payment.provider().name(),
                payment.providerPaymentId(), payment.status().name(), payment.failureReason(), payment.region().name(), payment.version(),
                payment.createdAt(), payment.updatedAt()));
    }

    private static Payment toDomain(PaymentJpaEntity entity) {
        return new Payment(
                entity.getId(), new BookingRef(BookingType.valueOf(entity.getBookingType()), entity.getBookingId()),
                new Money(entity.getAmountMinor(), entity.getCurrency()), entity.getCapturedMinor(), entity.getRefundedMinor(),
                ProviderType.valueOf(entity.getProvider()), entity.getProviderPaymentId(), PaymentStatus.valueOf(entity.getStatus()),
                entity.getFailureReason(), Region.valueOf(entity.getRegion()), entity.getVersion(), entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
