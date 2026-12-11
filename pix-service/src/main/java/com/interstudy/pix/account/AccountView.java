package com.interstudy.pix.account;

import java.util.UUID;

/**
 * Visão de uma conta do account-service, com apenas o que o Pix precisa.
 */
public record AccountView(UUID id, String holderName, String holderDocument) {
}
