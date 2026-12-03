package com.medimitra.bookingsaga.infrastructure.persistence;

import com.medimitra.bookingsaga.application.port.SagaRepository;
import com.medimitra.bookingsaga.domain.BookingSaga;
import com.medimitra.bookingsaga.domain.SagaStatus;
import com.medimitra.common.core.Money;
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
    public Optional<BookingSaga> findByAppointmentId(UUID appointmentId) {
        return jpaRepository.findByAppointmentId(appointmentId).map(JpaSagaRepository::toDomain);
    }

    @Override
    public void save(BookingSaga saga) {
        jpaRepository.save(new BookingSagaJpaEntity(
                saga.id(), saga.appointmentId(), saga.paymentId(), saga.amount().amountMinor(), saga.amount().currency(),
                saga.status().name(), saga.failureReason(), saga.createdAt(), saga.updatedAt()));
    }

    private static BookingSaga toDomain(BookingSagaJpaEntity entity) {
        return new BookingSaga(
                entity.getId(), entity.getAppointmentId(), entity.getPaymentId(), new Money(entity.getAmountMinor(), entity.getCurrency()),
                SagaStatus.valueOf(entity.getStatus()), entity.getFailureReason(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
