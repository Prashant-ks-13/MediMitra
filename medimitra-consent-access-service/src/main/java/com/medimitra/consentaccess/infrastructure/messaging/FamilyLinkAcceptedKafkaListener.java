package com.medimitra.consentaccess.infrastructure.messaging;

import com.medimitra.common.contracts.event.FamilyLinkAcceptedV1;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import org.springframework.kafka.annotation.KafkaListener;

/** Bridges the raw Kafka message onto {@link FamilyLinkAcceptedConsumer}; the topic/group come from this service's own config. */
public class FamilyLinkAcceptedKafkaListener {

    private final EventEnvelopeCodec codec;
    private final FamilyLinkAcceptedConsumer consumer;

    public FamilyLinkAcceptedKafkaListener(EventEnvelopeCodec codec, FamilyLinkAcceptedConsumer consumer) {
        this.codec = codec;
        this.consumer = consumer;
    }

    @KafkaListener(
            topics = "${medimitra.consent-access.topics.family-link-accepted}",
            groupId = "${medimitra.consent-access.topics.family-link-accepted-group}")
    public void onMessage(String rawEnvelopeJson) {
        EventEnvelope<FamilyLinkAcceptedV1> envelope = codec.decode(rawEnvelopeJson, FamilyLinkAcceptedV1.class);
        consumer.consume(envelope);
    }
}
