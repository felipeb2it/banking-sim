package com.interstudy.pix.key;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class PixKeyTypeTest {

    @ParameterizedTest
    @CsvSource({
            "CPF,   123.456.789-01,        12345678901",
            "EMAIL, ' Maria@Exemplo.COM ', maria@exemplo.com",
            "PHONE, '+55 (11) 98765-4321', +5511987654321",
    })
    void normalizesValidKeys(PixKeyType type, String raw, String expected) {
        assertThat(type.resolveValue(raw)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "CPF,   123",
            "CPF,   1234567890a",
            "EMAIL, maria.exemplo.com",
            "EMAIL, maria@exemplo",
            "PHONE, 11987654321",
            "PHONE, +1555123456",
    })
    void rejectsInvalidKeys(PixKeyType type, String raw) {
        assertThatThrownBy(() -> type.resolveValue(raw)).isInstanceOf(InvalidPixKeyException.class);
    }

    @Test
    void randomKeyIsGeneratedBySystem() {
        assertThat(PixKeyType.RANDOM.resolveValue(null)).hasSize(36);
        assertThatThrownBy(() -> PixKeyType.RANDOM.resolveValue("minha-chave"))
                .isInstanceOf(InvalidPixKeyException.class);
    }
}
