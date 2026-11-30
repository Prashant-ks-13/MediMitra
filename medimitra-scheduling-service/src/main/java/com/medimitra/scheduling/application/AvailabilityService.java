package com.medimitra.scheduling.application;

import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.scheduling.SchedulingErrorCodes;
import com.medimitra.scheduling.application.port.AvailabilityTemplateRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.AvailabilityTemplate;
import com.medimitra.scheduling.domain.Slot;
import com.medimitra.scheduling.domain.SlotGenerationStrategy;
import com.medimitra.scheduling.domain.TimeRange;
import com.medimitra.scheduling.domain.WeeklyWindow;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /doctors/{id}/availability-template}, {@code POST /doctors/{id}/slots/publish}
 * and {@code GET /doctors/{id}/slots}. There is no Provider Directory yet to issue a doctor their
 * own internal id — {@code doctorId} here is simply the doctor's own {@code userId}, same as every
 * other service's {@code doctorId} references (README section 9.1 ERD never models a separate one).
 */
public class AvailabilityService {

    private final AvailabilityTemplateRepository templateRepository;
    private final SlotRepository slotRepository;
    private final SlotGenerationStrategy strategy;
    private final IdGenerator idGenerator;

    public AvailabilityService(
            AvailabilityTemplateRepository templateRepository, SlotRepository slotRepository, SlotGenerationStrategy strategy,
            IdGenerator idGenerator) {
        this.templateRepository = templateRepository;
        this.slotRepository = slotRepository;
        this.strategy = strategy;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public AvailabilityTemplate setTemplate(UUID doctorId, UUID requestingUserId, List<WeeklyWindow> windows, int slotMinutes, ZoneId zone) {
        requireThisDoctor(doctorId, requestingUserId);
        AvailabilityTemplate template = new AvailabilityTemplate(doctorId, windows, slotMinutes, zone);
        templateRepository.save(template);
        return template;
    }

    @Transactional
    public List<Slot> publishWeek(UUID doctorId, UUID requestingUserId, LocalDate weekStart) {
        requireThisDoctor(doctorId, requestingUserId);
        AvailabilityTemplate template = templateRepository
                .findByDoctorId(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SchedulingErrorCodes.AVAILABILITY_TEMPLATE_NOT_FOUND, "no availability template for doctor " + doctorId));
        List<TimeRange> ranges = strategy.generate(template, weekStart);
        List<Slot> generated = ranges.stream().map(range -> Slot.open(idGenerator.newId(), doctorId, range.startAt(), range.endAt())).toList();
        slotRepository.saveAll(generated);
        return generated;
    }

    public List<Slot> slots(UUID doctorId, Instant from, Instant to) {
        return slotRepository.findByDoctorIdAndTimeRange(doctorId, from, to);
    }

    private static void requireThisDoctor(UUID doctorId, UUID requestingUserId) {
        if (!doctorId.equals(requestingUserId)) {
            throw new ConsentRequiredException(SchedulingErrorCodes.NOT_THIS_DOCTOR, "caller is not doctor " + doctorId);
        }
    }
}
