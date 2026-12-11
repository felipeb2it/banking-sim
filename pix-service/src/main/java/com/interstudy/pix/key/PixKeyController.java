package com.interstudy.pix.key;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/pix/keys")
class PixKeyController {

    private final PixKeyService keyService;

    PixKeyController(PixKeyService keyService) {
        this.keyService = keyService;
    }

    @PostMapping
    ResponseEntity<PixKeyResponse> register(@Valid @RequestBody RegisterPixKeyRequest request,
            UriComponentsBuilder uri) {
        PixKey key = keyService.register(request.accountId(), request.type(), request.value());
        return ResponseEntity.created(uri.path("/api/pix/keys/{value}").build(key.getKeyValue()))
                .body(PixKeyResponse.from(key));
    }

    @GetMapping("/{value}")
    PixKeyResponse get(@PathVariable String value) {
        return PixKeyResponse.from(keyService.findByValue(value));
    }

    @GetMapping
    List<PixKeyResponse> listByAccount(@RequestParam UUID accountId) {
        return keyService.listByAccount(accountId).stream().map(PixKeyResponse::from).toList();
    }

    @DeleteMapping("/{value}")
    ResponseEntity<Void> delete(@PathVariable String value) {
        keyService.delete(value);
        return ResponseEntity.noContent().build();
    }

    /**
     * @param value obrigatório, exceto para chaves do tipo RANDOM (geradas pelo sistema)
     */
    record RegisterPixKeyRequest(@NotNull UUID accountId, @NotNull PixKeyType type, @Size(max = 77) String value) {
    }

    record PixKeyResponse(UUID id, PixKeyType type, String value, UUID accountId, String ownerName,
            Instant createdAt) {

        static PixKeyResponse from(PixKey key) {
            return new PixKeyResponse(key.getId(), key.getType(), key.getKeyValue(), key.getAccountId(),
                    key.getOwnerName(), key.getCreatedAt());
        }
    }
}
