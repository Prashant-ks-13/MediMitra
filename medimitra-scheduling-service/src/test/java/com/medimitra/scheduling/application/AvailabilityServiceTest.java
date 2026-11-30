package com.medimitra.scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.scheduling.application.port.AvailabilityTemplateRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.AvailabilityTemplate;
import com.medimitra.scheduling.domain.FixedIntervalStrategy;
import com.medimitra.scheduling.domain.Slot;
import com.medimitra.scheduling.domain.WeeklyWindow;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AvailabilityServiceTest {

    private AvailabilityService service(AvailabilityTemplateRepository templateRepository, SlotRepository slotRepository) {
        return new AvailabilityService(templateRepository, slotRepository, new FixedIntervalStrategy(), new RandomIdGenerator());
    }

    @Test
    void setTemplateSavesWhenTheCallerIsTheDoctor() {
        UUID doctorId = UUID.randomUUID();
        AvailabilityTemplateRepository templateRepository = mock(AvailabilityTemplateRepository.class);
        AvailabilityService service = service(templateRepository, mock(SlotRepository.class));
        List<WeeklyWindow> windows = List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)));

        AvailabilityTemplate template = service.setTemplate(doctorId, doctorId, windows, 30, ZoneId.of("Asia/Kolkata"));

        assertEquals(doctorId, template.doctorId());
        verify(templateRepository).save(template);
    }

    @Test
    void rejectsSetTemplateFromSomeoneOtherThanTheDoctor() {
        UUID doctorId = UUID.randomUUID();
        AvailabilityService service = service(mock(AvailabilityTemplateRepository.class), mock(SlotRepository.class));

        assertThrows(
                ConsentRequiredException.class,
                () -> service.setTemplate(doctorId, UUID.randomUUID(), List.of(), 30, ZoneId.of("UTC")));
    }

    @Test
    void publishWeekGeneratesAndSavesSlotsFromTheStoredTemplate() {
        UUID doctorId = UUID.randomUUID();
        AvailabilityTemplate template = new AvailabilityTemplate(
                doctorId, List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0))), 30, ZoneId.of("UTC"));
        AvailabilityTemplateRepository templateRepository = mock(AvailabilityTemplateRepository.class);
        when(templateRepository.findByDoctorId(doctorId)).thenReturn(Optional.of(template));
        SlotRepository slotRepository = mock(SlotRepository.class);
        AvailabilityService service = service(templateRepository, slotRepository);

        List<Slot> generated = service.publishWeek(doctorId, doctorId, LocalDate.of(2026, 1, 5));

        assertEquals(2, generated.size());
        verify(slotRepository).saveAll(generated);
    }

    @Test
    void rejectsPublishWeekWhenNoTemplateExists() {
        UUID doctorId = UUID.randomUUID();
        AvailabilityTemplateRepository templateRepository = mock(AvailabilityTemplateRepository.class);
        when(templateRepository.findByDoctorId(doctorId)).thenReturn(Optional.empty());
        AvailabilityService service = service(templateRepository, mock(SlotRepository.class));

        assertThrows(ResourceNotFoundException.class, () -> service.publishWeek(doctorId, doctorId, LocalDate.of(2026, 1, 5)));
    }

    @Test
    void slotsDelegatesDirectlyToTheRepository() {
        UUID doctorId = UUID.randomUUID();
        SlotRepository slotRepository = mock(SlotRepository.class);
        when(slotRepository.findByDoctorIdAndTimeRange(any(), any(), any())).thenReturn(List.of());
        AvailabilityService service = service(mock(AvailabilityTemplateRepository.class), slotRepository);

        assertEquals(List.of(), service.slots(doctorId, null, null));
    }
}
