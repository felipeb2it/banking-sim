package com.interstudy.card.creditcard;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/cards")
class CreditCardController {

    private final CreditCardService cardService;

    CreditCardController(CreditCardService cardService) {
        this.cardService = cardService;
    }

    @PostMapping
    ResponseEntity<IssuedCardResponse> issue(@Valid @RequestBody IssueCardRequest request,
            UriComponentsBuilder uri) {
        IssuedCard issued = cardService.issue(request.accountId(), request.brand(), request.creditLimit(),
                request.dueDay());
        return ResponseEntity.created(uri.path("/api/cards/{id}").build(issued.card().getId()))
                .body(new IssuedCardResponse(issued.number(), CardResponse.from(issued.card())));
    }

    @GetMapping("/{id}")
    CardResponse get(@PathVariable UUID id) {
        return CardResponse.from(cardService.get(id));
    }

    @GetMapping
    List<CardResponse> listByAccount(@RequestParam UUID accountId) {
        return cardService.listByAccount(accountId).stream().map(CardResponse::from).toList();
    }

    @PostMapping("/{id}/block")
    CardResponse block(@PathVariable UUID id) {
        return CardResponse.from(cardService.block(id));
    }

    @PostMapping("/{id}/unblock")
    CardResponse unblock(@PathVariable UUID id) {
        return CardResponse.from(cardService.unblock(id));
    }

    /**
     * @param dueDay dia de vencimento da fatura (1 a 28, para existir em todos os meses)
     */
    record IssueCardRequest(
            @NotNull UUID accountId,
            @NotNull CardBrand brand,
            @NotNull @DecimalMin("100.00") @Digits(integer = 15, fraction = 2) BigDecimal creditLimit,
            @NotNull @Min(1) @Max(28) Integer dueDay) {
    }

    record CardResponse(
            UUID id,
            UUID accountId,
            String holderName,
            CardBrand brand,
            String maskedNumber,
            YearMonth expiration,
            BigDecimal creditLimit,
            BigDecimal availableLimit,
            int dueDay,
            CardStatus status,
            Instant createdAt) {

        static CardResponse from(CreditCard c) {
            return new CardResponse(c.getId(), c.getAccountId(), c.getHolderName(), c.getBrand(), c.maskedNumber(),
                    c.getExpiration(), c.getCreditLimit(), c.getAvailableLimit(), c.getDueDay(), c.getStatus(),
                    c.getCreatedAt());
        }
    }

    /**
     * O número completo só aparece nesta resposta, na emissão.
     */
    record IssuedCardResponse(String number, CardResponse card) {
    }
}
