package com.bankingsim.card.account;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import com.bankingsim.card.shared.ExternalServiceException;

/**
 * Anti-corruption layer between the card service and account-service: translates HTTP responses into card-domain exceptions.
 * Debits and credits are idempotent by {@code referenceId}, so they can be safely retried.
 */
@Component
public class AccountGateway {

    private final AccountClient client;

    AccountGateway(AccountClient client) {
        this.client = client;
    }

    public AccountView get(UUID accountId) {
        return call(accountId, () -> client.get(accountId));
    }

    public void debit(UUID accountId, BigDecimal amount, String description, String referenceId) {
        call(accountId, () -> {
            client.debit(accountId, new AccountClient.Movement(amount, description, referenceId));
            return null;
        });
    }

    public void credit(UUID accountId, BigDecimal amount, String description, String referenceId) {
        call(accountId, () -> {
            client.credit(accountId, new AccountClient.Movement(amount, description, referenceId));
            return null;
        });
    }

    private static <T> T call(UUID accountId, Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                throw new AccountNotFoundException(accountId);
            }
            if (ex.getStatusCode().isSameCodeAs(HttpStatus.UNPROCESSABLE_CONTENT)) {
                ProblemDetail problem = ex.getResponseBodyAs(ProblemDetail.class);
                throw new AccountOperationRejectedException(codeOf(problem),
                        problem != null ? problem.getDetail() : ex.getMessage());
            }
            throw new ExternalServiceException("Unexpected response from the account service", ex);
        } catch (RestClientException ex) {
            throw new ExternalServiceException("Account service unavailable", ex);
        }
    }

    private static String codeOf(ProblemDetail problem) {
        return Optional.ofNullable(problem)
                .map(ProblemDetail::getProperties)
                .map((Map<String, Object> properties) -> properties.get("code"))
                .map(Object::toString)
                .orElse("ACCOUNT_OPERATION_REJECTED");
    }
}
