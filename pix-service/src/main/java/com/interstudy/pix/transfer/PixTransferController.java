package com.interstudy.pix.transfer;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Transferências Pix. A transferência é criada (201) mesmo quando é recusada: o resultado
 * vem no campo {@code status} (COMPLETED ou FAILED, com {@code failureReason}).
 */
@RestController
@RequestMapping("/api/pix/transfers")
class PixTransferController {

    private final PixTransferService transferService;

    PixTransferController(PixTransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    ResponseEntity<PixTransferResponse> transfer(
            @RequestHeader(name = "Idempotency-Key", required = false) @Size(max = 64) String idempotencyKey,
            @Valid @RequestBody TransferRequest request, UriComponentsBuilder uri) {
        PixTransfer transfer = transferService.transfer(new TransferCommand(request.payerAccountId(),
                request.payeeKey(), request.amount(), request.description(), idempotencyKey, null));
        return ResponseEntity.created(uri.path("/api/pix/transfers/{id}").build(transfer.getId()))
                .body(PixTransferResponse.from(transfer));
    }

    @GetMapping("/{id}")
    PixTransferResponse get(@PathVariable UUID id) {
        return PixTransferResponse.from(transferService.get(id));
    }

    @GetMapping
    Page<PixTransferResponse> listByAccount(@RequestParam UUID accountId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return transferService.listByAccount(accountId, pageable).map(PixTransferResponse::from);
    }

    record TransferRequest(
            @NotNull UUID payerAccountId,
            @NotBlank @Size(max = 77) String payeeKey,
            @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount,
            @Size(max = 140) String description) {
    }
}
