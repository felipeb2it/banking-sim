package com.interstudy.card.account;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Cliente HTTP declarativo do account-service. A implementação é gerada pelo Spring
 * (veja {@link AccountClientConfiguration}). Use-o sempre através do {@link AccountGateway}.
 */
@HttpExchange("/api/accounts")
interface AccountClient {

    @GetExchange("/{id}")
    AccountView get(@PathVariable UUID id);

    @PostExchange("/{id}/debits")
    void debit(@PathVariable UUID id, @RequestBody Movement movement);

    @PostExchange("/{id}/credits")
    void credit(@PathVariable UUID id, @RequestBody Movement movement);

    record Movement(BigDecimal amount, String description, String referenceId) {
    }
}
