package com.bankingsim.card.account;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Registers {@link AccountClient} in the "accounts" group. The base URL comes from
 * {@code spring.http.serviceclient.accounts.base-url}.
 */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "accounts", types = AccountClient.class)
class AccountClientConfiguration {
}
