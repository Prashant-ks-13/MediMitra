package com.medimitra.scheduling.infrastructure.persistence;

import com.medimitra.scheduling.application.port.AvailabilityTemplateRepository;
import com.medimitra.scheduling.domain.AvailabilityTemplate;
import com.medimitra.scheduling.domain.WeeklyWindow;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link AvailabilityTemplate} and the package-private
 * JPA entity. Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in
 * {@code config} — a factory method in a different package couldn't reference the package-private
 * {@link AvailabilityTemplateJpaRepository} constructor parameter type at all.
 */
@Repository
public class JpaAvailabilityTemplateRepository implements AvailabilityTemplateRepository {

    private final AvailabilityTemplateJpaRepository jpaRepository;

    public JpaAvailabilityTemplateRepository(AvailabilityTemplateJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<AvailabilityTemplate> findByDoctorId(UUID doctorId) {
        return jpaRepository.findById(doctorId).map(JpaAvailabilityTemplateRepository::toDomain);
    }

    @Override
    public void save(AvailabilityTemplate template) {
        List<WeeklyWindowEmbeddable> windows = template
                .windows()
                .stream()
                .map(w -> new WeeklyWindowEmbeddable(w.dayOfWeek().name(), w.startTime(), w.endTime()))
                .toList();
        jpaRepository.save(new AvailabilityTemplateJpaEntity(template.doctorId(), windows, template.slotMinutes(), template.zone().getId()));
    }

    private static AvailabilityTemplate toDomain(AvailabilityTemplateJpaEntity entity) {
        List<WeeklyWindow> windows = entity
                .getWindows()
                .stream()
                .map(w -> new WeeklyWindow(DayOfWeek.valueOf(w.getDayOfWeek()), w.getStartTime(), w.getEndTime()))
                .toList();
        return new AvailabilityTemplate(entity.getDoctorId(), windows, entity.getSlotMinutes(), ZoneId.of(entity.getZone()));
    }
}
