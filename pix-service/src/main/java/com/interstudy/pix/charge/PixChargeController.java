package com.interstudy.pix.charge;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.interstudy.pix.transfer.PixTransfer;
import com.interstudy.pix.transfer.PixTransferResponse;

/**
 * Cobranças Pix: o Pix usado como meio de pagamento.
 */
@RestController
@RequestMapping("/api/pix/charges")
class PixChargeController {

    private static final long DEFAULT_EXPIRATION_SECONDS = 3600;

    private final PixChargeService chargeService;
    private final Clock clock;

    PixChargeController(PixChargeService chargeService, Clock clock) {
        this.chargeService = chargeService;
        this.clock = clock;
    }

    @PostMapping
    ResponseEntity<PixChargeResponse> create(@Valid @RequestBody CreateChargeRequest request,
            UriComponentsBuilder uri) {
        long expiresIn = request.expiresInSeconds() != null ? request.expiresInSeconds() : DEFAULT_EXPIRATION_SECONDS;
        PixCharge charge = chargeService.create(request.receiverKey(), request.amount(), request.description(),
                Duration.ofSeconds(expiresIn));
        return ResponseEntity.created(uri.path("/api/pix/charges/{txid}").build(charge.getTxid()))
                .body(PixChargeResponse.from(charge, clock.instant()));
    }

    @GetMapping("/{txid}")
    PixChargeResponse get(@PathVariable String txid) {
        return PixChargeResponse.from(chargeService.get(txid), clock.instant());
    }

    @PostMapping("/{txid}/payments")
    ResponseEntity<PixTransferResponse> pay(@PathVariable String txid,
            @RequestHeader(name = "Idempotency-Key", required = false) @Size(max = 64) String idempotencyKey,
            @Valid @RequestBody PayChargeRequest request, UriComponentsBuilder uri) {
        PixTransfer transfer = chargeService.pay(txid, request.payerAccountId(), idempotencyKey);
        return ResponseEntity.created(uri.path("/api/pix/transfers/{id}").build(transfer.getId()))
                .body(PixTransferResponse.from(transfer));
    }

    record CreateChargeRequest(
            @NotBlank @Size(max = 77) String receiverKey,
            @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 140) String description,
            @Min(60) @Max(86_400) Long expiresInSeconds) {
    }

    record PayChargeRequest(@NotNull UUID payerAccountId) {
    }

    record PixChargeResponse(
            UUID id,
            String txid,
            String receiverKey,
            String receiverName,
            BigDecimal amount,
            String description,
            PixChargeStatus status,
            Instant expiresAt,
            UUID transferId,
            Instant paidAt,
            Instant createdAt) {

        static PixChargeResponse from(PixCharge c, Instant now) {
            return new PixChargeResponse(c.getId(), c.getTxid(), c.getReceiverKey(), c.getReceiverName(),
                    c.getAmount(), c.getDescription(), c.statusAt(now), c.getExpiresAt(), c.getTransferId(),
                    c.getPaidAt(), c.getCreatedAt());
        }
    }
}
