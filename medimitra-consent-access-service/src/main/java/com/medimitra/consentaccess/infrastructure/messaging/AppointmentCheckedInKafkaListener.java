package com.medimitra.consentaccess.infrastructure.messaging;

import com.medimitra.common.contracts.event.AppointmentCheckedInV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link AppointmentCheckedInConsumer}; the topic/group come from this service's own config. */
public class AppointmentCheckedInKafkaListener {

    private final EventEnvelopeCodec codec;
    private final AppointmentCheckedInConsumer consumer;

    public AppointmentCheckedInKafkaListener(EventEnvelopeCodec codec, AppointmentCheckedInConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.consent-access.topics.appointment-checked-in}",
            groupId = "${medimitra.consent-access.topics.appointment-checked-in-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<AppointmentCheckedInV1> envelope = codec.decode(rawEnvelopeJson, AppointmentCheckedInV1.class);
        consumer.consume(envelope);
    }
}
