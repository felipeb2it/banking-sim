package com.interstudy.card.invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cards/{cardId}/invoices")
class InvoiceController {

    private final InvoiceService invoiceService;

    InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    List<InvoiceSummaryResponse> list(@PathVariable UUID cardId) {
        return invoiceService.list(cardId).stream().map(InvoiceSummaryResponse::from).toList();
    }

    @GetMapping("/{invoiceId}")
    InvoiceResponse get(@PathVariable UUID cardId, @PathVariable UUID invoiceId) {
        return InvoiceResponse.from(invoiceService.get(cardId, invoiceId));
    }

    /**
     * Antecipa o fechamento da fatura (atalho para simulação; normalmente o fechamento é automático).
     */
    @PostMapping("/{invoiceId}/close")
    InvoiceResponse close(@PathVariable UUID cardId, @PathVariable UUID invoiceId) {
        return InvoiceResponse.from(invoiceService.close(cardId, invoiceId));
    }

    @PostMapping("/{invoiceId}/payment")
    InvoiceResponse pay(@PathVariable UUID cardId, @PathVariable UUID invoiceId) {
        return InvoiceResponse.from(invoiceService.pay(cardId, invoiceId));
    }

    record InvoiceSummaryResponse(
            UUID id,
            YearMonth referenceMonth,
            LocalDate closingDate,
            LocalDate dueDate,
            InvoiceStatus status,
            BigDecimal totalAmount,
            Instant paidAt) {

        static InvoiceSummaryResponse from(Invoice i) {
            return new InvoiceSummaryResponse(i.getId(), i.getReferenceMonth(), i.getClosingDate(), i.getDueDate(),
                    i.getStatus(), i.getTotalAmount(), i.getPaidAt());
        }
    }

    record InvoiceResponse(
            UUID id,
            UUID cardId,
            YearMonth referenceMonth,
            LocalDate closingDate,
            LocalDate dueDate,
            InvoiceStatus status,
            BigDecimal totalAmount,
            Instant paidAt,
            List<ItemResponse> items) {

        static InvoiceResponse from(Invoice i) {
            return new InvoiceResponse(i.getId(), i.getCardId(), i.getReferenceMonth(), i.getClosingDate(),
                    i.getDueDate(), i.getStatus(), i.getTotalAmount(), i.getPaidAt(),
                    i.getItems().stream().map(ItemResponse::from).toList());
        }
    }

    record ItemResponse(UUID purchaseId, String description, String installment, BigDecimal amount) {

        static ItemResponse from(InvoiceItem item) {
            return new ItemResponse(item.getPurchaseId(), item.getDescription(),
                    item.getInstallmentNumber() + "/" + item.getTotalInstallments(), item.getAmount());
        }
    }
}
