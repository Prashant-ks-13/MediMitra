package com.medimitra.laborder.application.port;

import com.medimitra.laborder.domain.ResultFlag;

/** One line of the lab's signed result payload, before {@code ResultPublishingService} mints an {@code observationId} for it. */
public record ResultPayloadLine(String testCode, double value, String unit, String referenceRange, ResultFlag flag) {
}
