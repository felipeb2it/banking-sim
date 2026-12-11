package com.interstudy.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class AccountApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void opensAccountWithInitialDeposit() {
        MvcTestResult result = openAccount("11111111111", "250.00");

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.balance").asNumber().satisfies(
                        balance -> assertThat(balance.doubleValue()).isEqualTo(250.00));
        assertThat(result.getResponse().getHeader("Location")).contains("/api/accounts/");
    }

    @Test
    void rejectsSecondAccountForSameDocument() {
        openAccount("22222222222", "0");

        assertThat(openAccount("22222222222", "0"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.code").isEqualTo("DUPLICATE_ACCOUNT");
    }

    @Test
    void rejectsInvalidRequest() {
        assertThat(mvc.post().uri("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"holderName": "", "holderDocument": "123"}
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void debitWithoutFundsReturnsInsufficientFunds() throws Exception {
        String id = idOf(openAccount("33333333333", "10.00"));

        assertThat(move(id, "debits", "10.01", "ref-1"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.code").isEqualTo("INSUFFICIENT_FUNDS");
    }

    @Test
    void repeatedDebitWithSameReferenceIsAppliedOnlyOnce() throws Exception {
        String id = idOf(openAccount("44444444444", "100.00"));

        assertThat(move(id, "debits", "40.00", "pix-123")).hasStatusOk();
        assertThat(move(id, "debits", "40.00", "pix-123")).hasStatusOk();

        assertThat(mvc.get().uri("/api/accounts/{id}", id))
                .bodyJson().extractingPath("$.balance").asNumber().satisfies(
                        balance -> assertThat(balance.doubleValue()).isEqualTo(60.00));
    }

    @Test
    void reusingReferenceWithDifferentAmountIsRejected() throws Exception {
        String id = idOf(openAccount("55555555555", "100.00"));
        move(id, "debits", "40.00", "pix-456");

        assertThat(move(id, "debits", "41.00", "pix-456"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.code").isEqualTo("REFERENCE_CONFLICT");
    }

    @Test
    void listsEntriesNewestFirst() throws Exception {
        String id = idOf(openAccount("66666666666", "100.00"));
        move(id, "debits", "1.00", "ref-a");

        assertThat(mvc.get().uri("/api/accounts/{id}/entries", id))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.page.totalElements").isEqualTo(2);
    }

    @Test
    void unknownAccountReturnsNotFound() {
        assertThat(mvc.get().uri("/api/accounts/{id}", "00000000-0000-0000-0000-000000000000"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    private MvcTestResult openAccount(String document, String initialDeposit) {
        return mvc.post().uri("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"holderName": "Cliente Teste", "holderDocument": "%s", "initialDeposit": %s}
                        """.formatted(document, initialDeposit))
                .exchange();
    }

    private MvcTestResult move(String accountId, String operation, String amount, String referenceId) {
        return mvc.post().uri("/api/accounts/{id}/{operation}", accountId, operation)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"amount": %s, "description": "Teste", "referenceId": "%s"}
                        """.formatted(amount, referenceId))
                .exchange();
    }

    private static String idOf(MvcTestResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }
}
