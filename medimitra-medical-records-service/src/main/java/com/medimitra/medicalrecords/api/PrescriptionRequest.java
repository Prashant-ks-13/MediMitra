package com.medimitra.medicalrecords.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record PrescriptionRequest(@Valid @NotEmpty List<PrescriptionItemDto> items) {
}
