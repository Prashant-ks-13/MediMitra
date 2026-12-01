package com.medimitra.common.contracts.event;

import com.medimitra.common.core.Money;
import java.time.Instant;
import java.util.UUID;

/** Published by Payment on {@code refund.succeeded} (README section 10.7's sequence diagram); Notification consumes it to tell the patient. */
public record RefundSucceededV1(UUID refundId, UUID paymentId, Money amount, Instant succeededAt) {
}
