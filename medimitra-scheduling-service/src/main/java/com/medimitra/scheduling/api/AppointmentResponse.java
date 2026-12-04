package com.medimitra.scheduling.api;

import com.medimitra.scheduling.domain.Appointment;
import com.medimitra.scheduling.domain.AppointmentStatus;
import java.time.Instant;
import java.util.UUID;

public record AppointmentResponse(
        UUID id,
        UUID slotId,
        UUID patientId,
        UUID bookedBy,
        String mode,
        String preferredMethod,
        AppointmentStatus status,
        String cancelledReason,
        Instant createdAt,
        Instant updatedAt) {

    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.id(), appointment.slotId(), appointment.patientId(), appointment.bookedBy(), appointment.mode(),
                appointment.preferredMethod(), appointment.status(), appointment.cancelledReason(), appointment.createdAt(),
                appointment.updatedAt());
    }
}
