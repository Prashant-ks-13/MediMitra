package com.medimitra.payment.infrastructure.persistence;

import com.medimitra.payment.application.port.RefundRepository;
import com.medimitra.payment.domain.Refund;
import com.medimitra.payment.domain.RefundStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Refund} and the package-private JPA entity.
 * Self-registering via {@code @Repository} — see {@code JpaPaymentRepository}'s Javadoc for why.
 */
@Repository
public class JpaRefundRepository implements RefundRepository {

    private final RefundJpaRepository jpaRepository;

    public JpaRefundRepository(RefundJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Refund> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaRefundRepository::toDomain);
    }

    @Override
    public boolean existsByPaymentIdAndReasonRef(UUID paymentId, String reasonRef) {
        return jpaRepository.existsByPaymentIdAndReasonRef(paymentId, reasonRef);
    }

    @Override
    public List<Refund> findStaleSubmitted(Instant updatedBefore) {
        return jpaRepository
                .findByStatusAndUpdatedAtBefore(RefundStatus.SUBMITTED.name(), updatedBefore)
                .stream()
                .map(JpaRefundRepository::toDomain)
                .toList();
    }

    @Override
    public void save(Refund refund) {
        jpaRepository.save(new RefundJpaEntity(
                refund.id(), refund.paymentId(), refund.reasonRef(), refund.amountMinor(), refund.status().name(),
                refund.providerRefundId(), refund.failureReason(), refund.attempts(), refund.version(), refund.createdAt(),
                refund.updatedAt()));
    }

    private static Refund toDomain(RefundJpaEntity entity) {
        return new Refund(
                entity.getId(), entity.getPaymentId(), entity.getReasonRef(), entity.getAmountMinor(),
                RefundStatus.valueOf(entity.getStatus()), entity.getProviderRefundId(), entity.getFailureReason(), entity.getAttempts(),
                entity.getVersion(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
