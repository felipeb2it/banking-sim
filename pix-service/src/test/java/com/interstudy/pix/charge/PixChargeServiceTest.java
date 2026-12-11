package com.interstudy.pix.charge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.interstudy.pix.account.AccountGateway;
import com.interstudy.pix.account.AccountOperationRejectedException;
import com.interstudy.pix.account.AccountView;
import com.interstudy.pix.key.PixKeyService;
import com.interstudy.pix.key.PixKeyType;
import com.interstudy.pix.shared.BusinessRuleException;
import com.interstudy.pix.transfer.PixTransfer;
import com.interstudy.pix.transfer.PixTransferStatus;

@SpringBootTest
class PixChargeServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

    @MockitoBean
    private AccountGateway accounts;

    @MockitoBean
    private Clock clock;

    @Autowired
    private PixKeyService keyService;

    @Autowired
    private PixChargeService chargeService;

    private final UUID payer = UUID.randomUUID();
    private final UUID receiver = UUID.randomUUID();
    private PixCharge charge;

    @BeforeEach
    void setUp() {
        given(clock.instant()).willReturn(NOW);
        given(accounts.get(payer)).willReturn(new AccountView(payer, "Ana", "11111111111"));
        given(accounts.get(receiver)).willReturn(new AccountView(receiver, "Loja do Bairro", "33333333333"));
        String receiverKey = keyService.register(receiver, PixKeyType.RANDOM, null).getKeyValue();
        charge = chargeService.create(receiverKey, new BigDecimal("59.90"), "Pedido #42", Duration.ofHours(1));
    }

    @Test
    void payingChargeTransfersToReceiverAndMarksItPaid() {
        PixTransfer transfer = chargeService.pay(charge.getTxid(), payer, null);

        assertThat(transfer.getStatus()).isEqualTo(PixTransferStatus.COMPLETED);
        assertThat(transfer.getChargeId()).isEqualTo(charge.getId());
        assertThat(transfer.getPayeeAccountId()).isEqualTo(receiver);
        PixCharge paid = chargeService.get(charge.getTxid());
        assertThat(paid.statusAt(NOW)).isEqualTo(PixChargeStatus.PAID);
        assertThat(paid.getTransferId()).isEqualTo(transfer.getId());
    }

    @Test
    void chargeCannotBePaidTwice() {
        chargeService.pay(charge.getTxid(), payer, null);

        assertThatThrownBy(() -> chargeService.pay(charge.getTxid(), payer, null))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("CHARGE_ALREADY_PAID"));
    }

    @Test
    void expiredChargeCannotBePaid() {
        given(clock.instant()).willReturn(NOW.plus(Duration.ofHours(2)));

        assertThatThrownBy(() -> chargeService.pay(charge.getTxid(), payer, null))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("CHARGE_EXPIRED"));
    }

    @Test
    void failedPaymentKeepsChargeActive() {
        willThrow(new AccountOperationRejectedException("INSUFFICIENT_FUNDS", "Saldo insuficiente"))
                .given(accounts).debit(eq(payer), any(), anyString(), anyString());

        PixTransfer transfer = chargeService.pay(charge.getTxid(), payer, null);

        assertThat(transfer.getStatus()).isEqualTo(PixTransferStatus.FAILED);
        assertThat(chargeService.get(charge.getTxid()).statusAt(NOW)).isEqualTo(PixChargeStatus.ACTIVE);
    }
}
