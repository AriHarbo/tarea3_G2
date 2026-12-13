package com.example.menu.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings, bound from the {@code app.*} keys of {@code application.yml}. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Token token) {

    /** Allowed origins, comma separated (empty: none). */
    public record Cors(String origins) {}

    /** Test token settings. The encryption key never appears in {@code toString()}. */
    public record Token(String encryptionKey, String issuer) {
        @Override
        public String toString() {
            return "Token[encryptionKey hidden, issuer=" + issuer + "]";
        }
    }
}
