package com.interstudy.account.web;

import java.util.UUID;

import jakarta.validation.Valid;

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
import org.springframework.web.util.UriComponentsBuilder;

import com.interstudy.account.Account;
import com.interstudy.account.AccountService;

@RestController
@RequestMapping("/api/accounts")
class AccountController {

    private final AccountService accountService;

    AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    ResponseEntity<AccountResponse> open(@Valid @RequestBody OpenAccountRequest request, UriComponentsBuilder uri) {
        Account account = accountService.open(request.holderName(), request.holderDocument(),
                request.initialDeposit());
        return ResponseEntity.created(uri.path("/api/accounts/{id}").build(account.getId()))
                .body(AccountResponse.from(account));
    }

    @GetMapping("/{id}")
    AccountResponse get(@PathVariable UUID id) {
        return AccountResponse.from(accountService.get(id));
    }

    @GetMapping("/{id}/entries")
    Page<EntryResponse> entries(@PathVariable UUID id,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return accountService.entries(id, pageable).map(EntryResponse::from);
    }

    @PostMapping("/{id}/debits")
    EntryResponse debit(@PathVariable UUID id, @Valid @RequestBody MovementRequest request) {
        return EntryResponse.from(
                accountService.debit(id, request.amount(), request.description(), request.referenceId()));
    }

    @PostMapping("/{id}/credits")
    EntryResponse credit(@PathVariable UUID id, @Valid @RequestBody MovementRequest request) {
        return EntryResponse.from(
                accountService.credit(id, request.amount(), request.description(), request.referenceId()));
    }
}
