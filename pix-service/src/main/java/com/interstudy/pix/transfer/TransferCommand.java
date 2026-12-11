package com.interstudy.pix.transfer;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Pedido de transferência Pix.
 *
 * @param idempotencyKey opcional; repetir o pedido com a mesma chave não gera uma segunda transferência
 * @param chargeId       preenchido quando a transferência paga uma cobrança Pix
 */
public record TransferCommand(
        UUID payerAccountId,
        String payeeKey,
        BigDecimal amount,
        String description,
        String idempotencyKey,
        UUID chargeId) {
}
