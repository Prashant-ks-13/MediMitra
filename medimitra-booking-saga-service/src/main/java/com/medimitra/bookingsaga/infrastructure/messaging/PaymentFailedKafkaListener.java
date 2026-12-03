package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.common.contracts.event.PaymentFailedV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link PaymentFailedConsumer}; the topic/group come from this service's own config. */
public class PaymentFailedKafkaListener {

    private final EventEnvelopeCodec codec;
    private final PaymentFailedConsumer consumer;

    public PaymentFailedKafkaListener(EventEnvelopeCodec codec, PaymentFailedConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.booking-saga.topics.payment-failed}",
            groupId = "${medimitra.booking-saga.topics.payment-failed-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<PaymentFailedV1> envelope = codec.decode(rawEnvelopeJson, PaymentFailedV1.class);
        consumer.consume(envelope);
    }
}
