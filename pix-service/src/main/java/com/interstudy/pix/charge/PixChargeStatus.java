package com.interstudy.pix.charge;

public enum PixChargeStatus {
    ACTIVE,
    /** Um pagamento está em andamento; impede pagamentos simultâneos da mesma cobrança. */
    PROCESSING,
    PAID,
    /** Calculado na leitura: cobrança ativa cujo prazo venceu. */
    EXPIRED
}
