package com.bankingsim.card.shared;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes an injectable {@link Clock}. Uses the São Paulo time zone because invoice dates
 * (closing, due) are calendar dates in Brazil.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Sao_Paulo");

    @Bean
    Clock clock() {
        return Clock.system(BUSINESS_ZONE);
    }
}
