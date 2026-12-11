package com.bankingsim.card.invoice;

import java.time.Clock;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily job that closes the invoices that reached their closing date.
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
        log.info("Daily invoice closing: {} invoice(s) closed", closed);
    }
}
