package com.bankingsim.pix.account;

import java.util.UUID;

/**
 * View of an account-service account, with only what Pix needs.
 */
public record AccountView(UUID id, String holderName, String holderDocument) {
}
