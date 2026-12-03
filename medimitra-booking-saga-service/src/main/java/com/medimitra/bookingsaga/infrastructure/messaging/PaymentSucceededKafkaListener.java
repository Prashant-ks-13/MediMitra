package com.medimitra.bookingsaga.infrastructure.messaging;

import com.medimitra.common.contracts.event.PaymentSucceededV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link PaymentSucceededConsumer}; the topic/group come from this service's own config. */
public class PaymentSucceededKafkaListener {

    private final EventEnvelopeCodec codec;
    private final PaymentSucceededConsumer consumer;

    public PaymentSucceededKafkaListener(EventEnvelopeCodec codec, PaymentSucceededConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.booking-saga.topics.payment-succeeded}",
            groupId = "${medimitra.booking-saga.topics.payment-succeeded-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<PaymentSucceededV1> envelope = codec.decode(rawEnvelopeJson, PaymentSucceededV1.class);
        consumer.consume(envelope);
    }
}
