package com.interstudy.pix.key;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Tipos de chave Pix, com as regras de formato de cada um.
 */
public enum PixKeyType {

    CPF {
        private static final Pattern FORMAT = Pattern.compile("\\d{11}");

        @Override
        String resolveValue(String raw) {
            String value = required(raw).replaceAll("[.\\-]", "");
            return validate(FORMAT, value, "CPF deve conter 11 dígitos");
        }
    },

    EMAIL {
        private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

        @Override
        String resolveValue(String raw) {
            String value = required(raw).strip().toLowerCase(Locale.ROOT);
            if (value.length() > 77) {
                throw new InvalidPixKeyException("E-mail deve ter no máximo 77 caracteres");
            }
            return validate(FORMAT, value, "E-mail inválido");
        }
    },

    PHONE {
        private static final Pattern FORMAT = Pattern.compile("^\\+55\\d{10,11}$");

        @Override
        String resolveValue(String raw) {
            String value = required(raw).replaceAll("[\\s()\\-]", "");
            return validate(FORMAT, value, "Telefone deve estar no formato +55DDNNNNNNNNN");
        }
    },

    /** Chave aleatória (EVP): gerada pelo sistema, não informada pelo cliente. */
    RANDOM {
        @Override
        String resolveValue(String raw) {
            if (raw != null && !raw.isBlank()) {
                throw new InvalidPixKeyException("O valor da chave aleatória é gerado pelo sistema e não deve ser informado");
            }
            return UUID.randomUUID().toString();
        }
    };

    /**
     * Valida e normaliza o valor informado pelo cliente, devolvendo o valor que será registrado.
     */
    abstract String resolveValue(String raw);

    private static String required(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidPixKeyException("O valor da chave é obrigatório para este tipo");
        }
        return raw;
    }

    private static String validate(Pattern format, String value, String message) {
        if (!format.matcher(value).matches()) {
            throw new InvalidPixKeyException(message);
        }
        return value;
    }
}
