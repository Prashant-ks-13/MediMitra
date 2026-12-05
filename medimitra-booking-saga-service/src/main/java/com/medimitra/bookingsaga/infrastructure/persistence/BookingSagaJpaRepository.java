package com.medimitra.bookingsaga.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Package-private: only {@link JpaSagaRepository} in this same package may use it directly. */
interface BookingSagaJpaRepository extends JpaRepository<BookingSagaJpaEntity, UUID> {

    Optional<BookingSagaJpaEntity> findByBookingReferenceId(UUID bookingReferenceId);

    List<BookingSagaJpaEntity> findByStatusAndCreatedAtBefore(String status, Instant olderThan);
}
