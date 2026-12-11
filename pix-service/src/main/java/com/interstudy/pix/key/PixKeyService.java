package com.interstudy.pix.key;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.interstudy.pix.account.AccountGateway;
import com.interstudy.pix.account.AccountView;

@Service
public class PixKeyService {

    /** Limite de chaves por conta de pessoa física, conforme o regulamento do Pix. */
    static final int MAX_KEYS_PER_ACCOUNT = 5;

    private final PixKeyRepository keys;
    private final AccountGateway accounts;
    private final Clock clock;

    PixKeyService(PixKeyRepository keys, AccountGateway accounts, Clock clock) {
        this.keys = keys;
        this.accounts = accounts;
        this.clock = clock;
    }

    @Transactional
    public PixKey register(UUID accountId, PixKeyType type, String rawValue) {
        String value = type.resolveValue(rawValue);
        AccountView account = accounts.get(accountId);

        if (type == PixKeyType.CPF && !value.equals(account.holderDocument())) {
            throw new PixKeyRuleException("KEY_OWNERSHIP", "A chave CPF deve ser o documento do titular da conta");
        }
        if (keys.existsByKeyValue(value)) {
            throw new PixKeyRuleException("KEY_ALREADY_REGISTERED", "Esta chave já está registrada");
        }
        if (keys.countByAccountId(accountId) >= MAX_KEYS_PER_ACCOUNT) {
            throw new PixKeyRuleException("KEY_LIMIT_REACHED",
                    "A conta já possui o limite de %d chaves".formatted(MAX_KEYS_PER_ACCOUNT));
        }
        return keys.save(new PixKey(type, value, accountId, account.holderName(), clock.instant()));
    }

    @Transactional(readOnly = true)
    public PixKey findByValue(String keyValue) {
        return keys.findByKeyValue(keyValue).orElseThrow(() -> new PixKeyNotFoundException(keyValue));
    }

    @Transactional(readOnly = true)
    public List<PixKey> listByAccount(UUID accountId) {
        return keys.findByAccountIdOrderByCreatedAt(accountId);
    }

    @Transactional
    public void delete(String keyValue) {
        keys.delete(findByValue(keyValue));
    }
}
