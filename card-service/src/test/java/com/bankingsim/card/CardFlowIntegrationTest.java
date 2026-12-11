package com.bankingsim.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bankingsim.card.account.AccountGateway;
import com.bankingsim.card.account.AccountOperationRejectedException;
import com.bankingsim.card.account.AccountView;
import com.bankingsim.card.creditcard.CardBrand;
import com.bankingsim.card.creditcard.CreditCard;
import com.bankingsim.card.creditcard.CreditCardService;
import com.bankingsim.card.creditcard.DeclineReason;
import com.bankingsim.card.invoice.Invoice;
import com.bankingsim.card.invoice.InvoiceService;
import com.bankingsim.card.invoice.InvoiceStatus;
import com.bankingsim.card.purchase.Purchase;
import com.bankingsim.card.purchase.PurchaseService;
import com.bankingsim.card.purchase.PurchaseStatus;
import com.bankingsim.card.shared.BusinessRuleException;

@SpringBootTest
class CardFlowIntegrationTest {

    @MockitoBean
    private AccountGateway accounts;

    @Autowired
    private CreditCardService cardService;

    @Autowired
    private PurchaseService purchaseService;

    @Autowired
    private InvoiceService invoiceService;

    private final UUID accountId = UUID.randomUUID();
    private CreditCard card;

    @BeforeEach
    void setUp() {
        given(accounts.get(accountId)).willReturn(new AccountView(accountId, "Carla"));
        card = cardService.issue(accountId, CardBrand.VISA, new BigDecimal("1000.00"), 10).card();
    }

    @Test
    void installmentPurchaseReservesLimitAndSpreadsAcrossConsecutiveInvoices() {
        Purchase purchase = purchaseService.authorize(card.getId(), "Electronics Store", new BigDecimal("300.00"), 3);

        assertThat(purchase.getStatus()).isEqualTo(PurchaseStatus.APPROVED);
        assertThat(cardService.get(card.getId()).getAvailableLimit()).isEqualByComparingTo("700.00");

        List<Invoice> invoices = invoiceService.list(card.getId());
        assertThat(invoices).hasSize(3)
                .allSatisfy(invoice -> assertThat(invoice.getTotalAmount()).isEqualByComparingTo("100.00"));
        assertThat(invoices.get(1).getReferenceMonth()).isEqualTo(invoices.get(0).getReferenceMonth().plusMonths(1));
        assertThat(invoices.get(2).getReferenceMonth()).isEqualTo(invoices.get(0).getReferenceMonth().plusMonths(2));
    }

    @Test
    void purchaseAboveAvailableLimitIsDeclined() {
        purchaseService.authorize(card.getId(), "Grocery Store", new BigDecimal("900.00"), 1);

        Purchase declined = purchaseService.authorize(card.getId(), "Grocery Store", new BigDecimal("100.01"), 1);

        assertThat(declined.getStatus()).isEqualTo(PurchaseStatus.DECLINED);
        assertThat(declined.getDeclineReason()).isEqualTo(DeclineReason.INSUFFICIENT_LIMIT);
        assertThat(cardService.get(card.getId()).getAvailableLimit()).isEqualByComparingTo("100.00");
    }

    @Test
    void blockedCardDeclinesPurchases() {
        cardService.block(card.getId());

        Purchase declined = purchaseService.authorize(card.getId(), "Grocery Store", new BigDecimal("10.00"), 1);

        assertThat(declined.getDeclineReason()).isEqualTo(DeclineReason.CARD_BLOCKED);
    }

    @Test
    void payingClosedInvoiceDebitsAccountAndRestoresLimit() {
        purchaseService.authorize(card.getId(), "Store", new BigDecimal("300.00"), 3);
        Invoice first = invoiceService.list(card.getId()).getFirst();

        assertThatThrownBy(() -> invoiceService.pay(card.getId(), first.getId()))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("INVOICE_NOT_CLOSED"));

        invoiceService.close(card.getId(), first.getId());
        Invoice paid = invoiceService.pay(card.getId(), first.getId());

        assertThat(paid.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(cardService.get(card.getId()).getAvailableLimit()).isEqualByComparingTo("800.00");
        then(accounts).should().debit(eq(accountId), eq(new BigDecimal("100.00")), anyString(),
                eq("invoice-" + first.getId()));
        assertThatThrownBy(() -> invoiceService.pay(card.getId(), first.getId()))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("INVOICE_ALREADY_PAID"));
    }

    @Test
    void invoiceStaysClosedWhenAccountHasNoFunds() {
        purchaseService.authorize(card.getId(), "Store", new BigDecimal("50.00"), 1);
        Invoice invoice = invoiceService.list(card.getId()).getFirst();
        invoiceService.close(card.getId(), invoice.getId());
        willThrow(new AccountOperationRejectedException("INSUFFICIENT_FUNDS", "Insufficient funds"))
                .given(accounts).debit(any(), any(), anyString(), anyString());

        assertThatThrownBy(() -> invoiceService.pay(card.getId(), invoice.getId()))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        ex -> assertThat(ex.code()).isEqualTo("INSUFFICIENT_FUNDS"));
        assertThat(invoiceService.get(card.getId(), invoice.getId()).getStatus()).isEqualTo(InvoiceStatus.CLOSED);
        assertThat(cardService.get(card.getId()).getAvailableLimit()).isEqualByComparingTo("950.00");
    }

    @Test
    void purchaseAfterManualCloseGoesToNextInvoice() {
        purchaseService.authorize(card.getId(), "Store", new BigDecimal("10.00"), 1);
        Invoice first = invoiceService.list(card.getId()).getFirst();
        invoiceService.close(card.getId(), first.getId());

        purchaseService.authorize(card.getId(), "Store", new BigDecimal("20.00"), 1);

        List<Invoice> invoices = invoiceService.list(card.getId());
        assertThat(invoices).hasSize(2);
        assertThat(invoices.get(1).getReferenceMonth()).isEqualTo(first.getReferenceMonth().plusMonths(1));
        assertThat(invoices.get(1).getTotalAmount()).isEqualByComparingTo("20.00");
    }

    @Test
    void dailyJobClosesInvoicesThatReachedClosingDate() {
        purchaseService.authorize(card.getId(), "Store", new BigDecimal("10.00"), 1);
        Invoice invoice = invoiceService.list(card.getId()).getFirst();

        invoiceService.closeDueInvoices(invoice.getClosingDate().minusDays(1));
        assertThat(invoiceService.get(card.getId(), invoice.getId()).getStatus()).isEqualTo(InvoiceStatus.OPEN);

        invoiceService.closeDueInvoices(invoice.getClosingDate());
        assertThat(invoiceService.get(card.getId(), invoice.getId()).getStatus()).isEqualTo(InvoiceStatus.CLOSED);
    }

    @Test
    void firstInvoiceIsTheOneOpenToday() {
        purchaseService.authorize(card.getId(), "Store", new BigDecimal("10.00"), 1);

        Invoice invoice = invoiceService.list(card.getId()).getFirst();

        assertThat(invoice.getClosingDate()).isAfter(LocalDate.now(ZoneId.of("America/Sao_Paulo")));
    }
}
