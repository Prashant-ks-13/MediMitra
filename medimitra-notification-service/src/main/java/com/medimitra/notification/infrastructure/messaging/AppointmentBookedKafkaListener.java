package com.medimitra.notification.infrastructure.messaging;

import com.medimitra.common.contracts.event.AppointmentBookedV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link AppointmentBookedConsumer}; the topic/group come from this service's own config. */
public class AppointmentBookedKafkaListener {

    private final EventEnvelopeCodec codec;
    private final AppointmentBookedConsumer consumer;

    public AppointmentBookedKafkaListener(EventEnvelopeCodec codec, AppointmentBookedConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.notification.topics.appointment-booked}",
            groupId = "${medimitra.notification.topics.appointment-booked-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<AppointmentBookedV1> envelope = codec.decode(rawEnvelopeJson, AppointmentBookedV1.class);
        consumer.consume(envelope);
    }
}
