package com.interstudy.pix;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Testa a API com o cliente HTTP real apontando para uma porta sem serviço,
 * para verificar a tradução de erros (validação, 404 e serviço de contas fora do ar).
 */
@SpringBootTest(properties = "spring.http.serviceclient.accounts.base-url=http://localhost:1")
@AutoConfigureMockMvc
class PixApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void invalidKeyIsRejected() {
        assertThat(registerKey("EMAIL", "nao-e-email"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.code").isEqualTo("INVALID_PIX_KEY");
    }

    @Test
    void missingRequiredFieldsAreRejected() {
        assertThat(mvc.post().uri("/api/pix/transfers").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownKeyReturnsNotFound() {
        assertThat(mvc.get().uri("/api/pix/keys/{value}", "ninguem@exemplo.com"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void accountServiceDownReturnsServiceUnavailable() {
        assertThat(registerKey("EMAIL", "maria@exemplo.com"))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult registerKey(String type, String value) {
        return mvc.post().uri("/api/pix/keys").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"accountId": "%s", "type": "%s", "value": "%s"}
                        """.formatted(UUID.randomUUID(), type, value))
                .exchange();
    }
}
