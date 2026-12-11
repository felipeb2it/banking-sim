package com.interstudy.card.invoice;

import java.time.Clock;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fecha diariamente as faturas que atingiram a data de fechamento.
 */
@Component
class InvoiceClosingJob {

    private static final Logger log = LoggerFactory.getLogger(InvoiceClosingJob.class);

    private final InvoiceService invoiceService;
    private final Clock clock;

    InvoiceClosingJob(InvoiceService invoiceService, Clock clock) {
        this.invoiceService = invoiceService;
        this.clock = clock;
    }

    @Scheduled(cron = "${card.invoice.closing-cron}", zone = "America/Sao_Paulo")
    void closeDueInvoices() {
        int closed = invoiceService.closeDueInvoices(LocalDate.now(clock));
        log.info("Fechamento diário de faturas: {} fatura(s) fechada(s)", closed);
    }
}
