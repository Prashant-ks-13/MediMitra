package com.medimitra.notification.infrastructure.messaging;

import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link LabOrderBookedConsumer}; the topic/group come from this service's own config. */
public class LabOrderBookedKafkaListener {

    private final EventEnvelopeCodec codec;
    private final LabOrderBookedConsumer consumer;

    public LabOrderBookedKafkaListener(EventEnvelopeCodec codec, LabOrderBookedConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.notification.topics.lab-order-booked}",
            groupId = "${medimitra.notification.topics.lab-order-booked-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<LabOrderBookedV1> envelope = codec.decode(rawEnvelopeJson, LabOrderBookedV1.class);
        consumer.consume(envelope);
    }
}
