package com.medimitra.providerdirectory.infrastructure.persistence;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.domain.Doctor;
import com.medimitra.providerdirectory.domain.VerificationStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Doctor} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — same reasoning as {@code JpaPatientRepository} in {@code medimitra-patient-profile-service}.
 */
@Repository
public class JpaDoctorRepository implements DoctorRepository {

    private final DoctorJpaRepository jpaRepository;

    public JpaDoctorRepository(DoctorJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public Optional<Doctor> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaDoctorRepository::toDomain);
    }

    @Override
    public void save(Doctor doctor) {
        Money fee = doctor.consultationFee();
        jpaRepository.save(new DoctorJpaEntity(
                doctor.id(), doctor.region().name(), doctor.licenceNumber(), doctor.specialties(), doctor.clinicIds(), doctor.languages(),
                fee == null ? null : fee.amountMinor(), fee == null ? null : fee.currency(), doctor.status().name(), doctor.rejectionReason(),
                doctor.createdAt(), doctor.updatedAt()));
    }

    private static Doctor toDomain(DoctorJpaEntity entity) {
        Money fee = entity.getConsultationFeeMinor() == null ? null : new Money(entity.getConsultationFeeMinor(), entity.getConsultationFeeCurrency());
        return new Doctor(
                entity.getId(), Region.valueOf(entity.getRegion()), entity.getLicenceNumber(), entity.getSpecialties(), entity.getClinicIds(),
                entity.getLanguages(), fee, VerificationStatus.valueOf(entity.getStatus()), entity.getRejectionReason(), entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
