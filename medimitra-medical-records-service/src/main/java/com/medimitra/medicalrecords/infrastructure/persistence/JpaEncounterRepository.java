package com.medimitra.medicalrecords.infrastructure.persistence;

import com.medimitra.common.core.Region;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.EncounterSource;
import com.medimitra.medicalrecords.domain.Prescription;
import com.medimitra.medicalrecords.domain.PrescriptionItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link Encounter} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — a factory method in a different package couldn't reference the package-private
 * {@link EncounterJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaEncounterRepository implements EncounterRepository {

    private final EncounterJpaRepository jpaRepository;

    public JpaEncounterRepository(EncounterJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Encounter> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaEncounterRepository::toDomain);
    }

    @Override
    public List<Encounter> findByPatientId(UUID patientId) {
        return jpaRepository.findByPatientId(patientId).stream().map(JpaEncounterRepository::toDomain).toList();
    }

    @Override
    public void save(Encounter encounter) {
        List<PrescriptionItemEmbeddable> items = new ArrayList<>();
        for (Prescription prescription : encounter.prescriptions()) {
            for (PrescriptionItem item : prescription.items()) {
                items.add(new PrescriptionItemEmbeddable(prescription.id(), item.medicine(), item.dosage(), item.frequency(), item.durationDays()));
            }
        }
        jpaRepository.save(new EncounterJpaEntity(
                encounter.id(), encounter.patientId(), encounter.doctorId(), encounter.appointmentId(), encounter.region().name(),
                encounter.visitAt(), encounter.chiefComplaint(), encounter.doctorNotes(), encounter.source().name(), items,
                encounter.createdAt()));
    }

    private static Encounter toDomain(EncounterJpaEntity entity) {
        Map<UUID, List<PrescriptionItem>> itemsByPrescriptionId = new LinkedHashMap<>();
        for (PrescriptionItemEmbeddable embeddable : entity.getPrescriptionItems()) {
            itemsByPrescriptionId
                    .computeIfAbsent(embeddable.getPrescriptionId(), id -> new ArrayList<>())
                    .add(new PrescriptionItem(embeddable.getMedicine(), embeddable.getDosage(), embeddable.getFrequency(), embeddable.getDurationDays()));
        }
        List<Prescription> prescriptions = itemsByPrescriptionId.entrySet().stream().map(e -> new Prescription(e.getKey(), e.getValue())).toList();
        return new Encounter(
                entity.getId(), entity.getPatientId(), entity.getDoctorId(), entity.getAppointmentId(), Region.valueOf(entity.getRegion()),
                entity.getVisitAt(), entity.getChiefComplaint(), entity.getDoctorNotes(), EncounterSource.valueOf(entity.getSource()),
                prescriptions, entity.getCreatedAt());
    }
}
