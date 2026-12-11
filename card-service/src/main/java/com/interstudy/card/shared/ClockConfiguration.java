package com.interstudy.card.shared;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Expõe um {@link Clock} injetável. Usa o fuso de São Paulo porque datas de fatura
 * (fechamento, vencimento) são datas de calendário no Brasil.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

    static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Sao_Paulo");

    @Bean
    Clock clock() {
        return Clock.system(BUSINESS_ZONE);
    }
}
