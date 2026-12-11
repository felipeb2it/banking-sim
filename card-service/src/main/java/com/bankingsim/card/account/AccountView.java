package com.bankingsim.card.account;

import java.util.UUID;

/**
 * View of an account-service account, with only what the card service needs.
 */
public record AccountView(UUID id, String holderName) {
}
