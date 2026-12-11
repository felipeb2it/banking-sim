package com.interstudy.card.account;

import java.util.UUID;

/**
 * Visão de uma conta do account-service, com apenas o que o serviço de cartões precisa.
 */
public record AccountView(UUID id, String holderName) {
}
