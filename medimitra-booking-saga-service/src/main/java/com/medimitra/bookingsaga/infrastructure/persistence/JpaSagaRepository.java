package com.medimitra.bookingsaga.infrastructure.persistence;

import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.bookingsaga.domain.BookingType;
import com.medimitra.bookingsaga.domain.SagaStatus;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link BookingSaga} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — same reasoning as {@code JpaAppointmentRepository} in {@code medimitra-scheduling-service}.
 */
@Repository
public class JpaSagaRepository implements SagaRepository {

    private final BookingSagaJpaRepository jpaRepository;

    public JpaSagaRepository(BookingSagaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<BookingSaga> findByBookingReferenceId(UUID bookingReferenceId) {
        return jpaRepository.findByBookingReferenceId(bookingReferenceId).map(JpaSagaRepository::toDomain);
    }

    @Override
    public void save(BookingSaga saga) {
        jpaRepository.save(new BookingSagaJpaEntity(
                saga.id(), saga.bookingType().name(), saga.bookingReferenceId(), saga.paymentId(), saga.amount().amountMinor(),
                saga.amount().currency(), saga.region().name(), saga.status().name(), saga.failureReason(), saga.createdAt(),
                saga.updatedAt()));
    }

    @Override
    public List<BookingSaga> findStuckPaymentCreated(Instant olderThan) {
        return jpaRepository.findByStatusAndCreatedAtBefore(SagaStatus.PAYMENT_CREATED.name(), olderThan).stream()
                .map(JpaSagaRepository::toDomain)
                .toList();
    }

    private static BookingSaga toDomain(BookingSagaJpaEntity entity) {
        return new BookingSaga(
                entity.getId(), BookingType.valueOf(entity.getBookingType()), entity.getBookingReferenceId(), entity.getPaymentId(),
                new Money(entity.getAmountMinor(), entity.getCurrency()), Region.valueOf(entity.getRegion()),
                SagaStatus.valueOf(entity.getStatus()), entity.getFailureReason(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
