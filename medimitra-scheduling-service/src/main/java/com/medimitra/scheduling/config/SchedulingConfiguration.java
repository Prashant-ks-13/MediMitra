package com.medimitra.scheduling.config;

import com.medimitra.common.core.IdGenerator;
import com.medimitra.scheduling.application.AvailabilityService;
import com.medimitra.scheduling.application.port.AvailabilityTemplateRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.FixedIntervalStrategy;
import com.medimitra.scheduling.domain.SlotGenerationStrategy;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** {@code AvailabilityTemplateRepository}/{@code SlotRepository} themselves are not wired here — their JPA adapters are {@code @Repository}-annotated and self-registering (see their Javadoc). */
@Configuration
public class SchedulingConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SlotGenerationStrategy slotGenerationStrategy() {
        return new FixedIntervalStrategy();
    }

    @Bean
    public AvailabilityService availabilityService(
            AvailabilityTemplateRepository templateRepository,
            SlotRepository slotRepository,
            SlotGenerationStrategy strategy,
            IdGenerator idGenerator) {
        return new AvailabilityService(templateRepository, slotRepository, strategy, idGenerator);
    }
}
