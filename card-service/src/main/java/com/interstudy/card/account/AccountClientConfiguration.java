package com.interstudy.card.account;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Registra o {@link AccountClient} no grupo "accounts". A URL base vem de
 * {@code spring.http.serviceclient.accounts.base-url}.
 */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "accounts", types = AccountClient.class)
class AccountClientConfiguration {
}
