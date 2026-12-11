package com.interstudy.card.purchase;

import java.math.BigDecimal;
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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.interstudy.card.creditcard.DeclineReason;

/**
 * Compras no cartão. A compra é criada (201) mesmo quando recusada: o resultado vem em {@code status}.
 */
@RestController
@RequestMapping("/api/cards/{cardId}/purchases")
class PurchaseController {

    private final PurchaseService purchaseService;

    PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @PostMapping
    ResponseEntity<PurchaseResponse> authorize(@PathVariable UUID cardId,
            @Valid @RequestBody PurchaseRequest request) {
        int installments = request.installments() != null ? request.installments() : 1;
        Purchase purchase = purchaseService.authorize(cardId, request.merchant(), request.amount(), installments);
        return ResponseEntity.status(201).body(PurchaseResponse.from(purchase));
    }

    @GetMapping
    Page<PurchaseResponse> list(@PathVariable UUID cardId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return purchaseService.list(cardId, pageable).map(PurchaseResponse::from);
    }

    record PurchaseRequest(
            @NotBlank @Size(max = 100) String merchant,
            @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Min(1) @Max(12) Integer installments) {
    }

    record PurchaseResponse(
            UUID id,
            UUID cardId,
            String merchant,
            BigDecimal amount,
            int installments,
            PurchaseStatus status,
            DeclineReason declineReason,
            Instant createdAt) {

        static PurchaseResponse from(Purchase p) {
            return new PurchaseResponse(p.getId(), p.getCardId(), p.getMerchant(), p.getAmount(),
                    p.getInstallments(), p.getStatus(), p.getDeclineReason(), p.getCreatedAt());
        }
    }
}
