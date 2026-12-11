package com.interstudy.pix.transfer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.interstudy.pix.account.AccountGateway;
import com.interstudy.pix.account.AccountNotFoundException;
import com.interstudy.pix.account.AccountOperationRejectedException;
import com.interstudy.pix.account.AccountView;
import com.interstudy.pix.key.PixKeyService;
import com.interstudy.pix.key.PixKeyType;
import com.interstudy.pix.shared.BusinessRuleException;
import com.interstudy.pix.shared.ExternalServiceException;

@SpringBootTest
class PixTransferServiceTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100.00");

    @MockitoBean
    private AccountGateway accounts;

    @Autowired
    private PixKeyService keyService;

    @Autowired
    private PixTransferService transferService;

    private final UUID payer = UUID.randomUUID();
    private final UUID payee = UUID.randomUUID();
    private String payeeKey;

    @BeforeEach
    void setUp() {
        given(accounts.get(payer)).willReturn(new AccountView(payer, "Ana", "11111111111"));
        given(accounts.get(payee)).willReturn(new AccountView(payee, "Bruno", "22222222222"));
        payeeKey = keyService.register(payee, PixKeyType.RANDOM, null).getKeyValue();
    }

    @Test
    void completesTransferDebitingPayerAndCreditingPayee() {
        PixTransfer transfer = transferService.transfer(command(AMOUNT, null));

        assertThat(transfer.getStatus()).isEqualTo(PixTransferStatus.COMPLETED);
        assertThat(transfer.getEndToEndId()).hasSize(32).startsWith("E" + PixTransfer.ISPB);
        assertThat(transfer.getPayeeName()).isEqualTo("Bruno");
        then(accounts).should().debit(eq(payer), eq(AMOUNT), anyString(), eq(transfer.getEndToEndId()));
        then(accounts).should().credit(eq(payee), eq(AMOUNT), anyString(), eq(transfer.getEndToEndId()));
    }

    @Test
    void failsWithoutCreditWhenPayerHasInsufficientFunds() {
        willThrow(new AccountOperationRejectedException("INSUFFICIENT_FUNDS", "Saldo insuficiente"))
                .given(accounts).debit(eq(payer), any(), anyString(), anyString());

        PixTransfer transfer = transferService.transfer(command(AMOUNT, null));

        assertThat(transfer.getStatus()).isEqualTo(PixTransferStatus.FAILED);
        assertThat(transfer.getFailureReason()).isEqualTo("INSUFFICIENT_FUNDS");
        then(accounts).should(never()).credit(any(), any(), anyString(), anyString());
    }

    @Test
    void refundsPayerWhenCreditToPayeeFails() {
        willThrow(new AccountNotFoundException(payee))
                .given(accounts).credit(eq(payee), any(), anyString(), anyString());

        PixTransfer transfer = transferService.transfer(command(AMOUNT, null));

        assertThat(transfer.getStatus()).isEqualTo(PixTransferStatus.FAILED);
        assertThat(transfer.getFailureReason()).isEqualTo("PAYEE_CREDIT_FAILED");
        then(accounts).should()
                .credit(eq(payer), eq(AMOUNT), anyString(), eq(transfer.getEndToEndId() + "-REFUND"));
    }

    @Test
    void sameIdempotencyKeyDoesNotTransferTwice() {
        String key = UUID.randomUUID().toString();

        PixTransfer first = transferService.transfer(command(AMOUNT, key));
        PixTransfer second = transferService.transfer(command(AMOUNT, key));

        assertThat(second.getId()).isEqualTo(first.getId());
        then(accounts).should(times(1)).debit(eq(payer), any(), anyString(), anyString());
    }

    @Test
    void reusingIdempotencyKeyWithDifferentDataIsRejected() {
        String key = UUID.randomUUID().toString();
        transferService.transfer(command(AMOUNT, key));

        assertThatThrownBy(() -> transferService.transfer(command(new BigDecimal("1.00"), key)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void pendingTransferIsResumedWhenClientRetries() {
        String key = UUID.randomUUID().toString();
        willThrow(new ExternalServiceException("Serviço de contas indisponível", null))
                .willDoNothing()
                .given(accounts).credit(eq(payee), any(), anyString(), anyString());

        assertThatThrownBy(() -> transferService.transfer(command(AMOUNT, key)))
                .isInstanceOf(ExternalServiceException.class);
        PixTransfer retried = transferService.transfer(command(AMOUNT, key));

        assertThat(retried.getStatus()).isEqualTo(PixTransferStatus.COMPLETED);
        // o débito é repetido com o mesmo endToEndId; o account-service garante que só é aplicado uma vez
        then(accounts).should(times(2))
                .debit(eq(payer), eq(AMOUNT), anyString(), eq(retried.getEndToEndId()));
    }

    @Test
    void rejectsTransferToOwnAccount() {
        String ownKey = keyService.register(payer, PixKeyType.RANDOM, null).getKeyValue();

        assertThatThrownBy(() -> transferService.transfer(
                new TransferCommand(payer, ownKey, AMOUNT, null, null, null)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("SAME_ACCOUNT"));
    }

    private TransferCommand command(BigDecimal amount, String idempotencyKey) {
        return new TransferCommand(payer, payeeKey, amount, "Teste", idempotencyKey, null);
    }
}
