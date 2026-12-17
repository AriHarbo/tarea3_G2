
package com.example.menu.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings, bound from the app.* keys of application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Token token) {

    /** Allowed origins, comma separated (empty: none). */
    public record Cors(String origins) {}

    /** Test token and cryptographic settings. */
    public record Token(
            String encryptionKey,
            String issuer,
            String publicKey,
            String privateKey
    ) {
        @Override
        public String toString() {
            return "Token[cryptographic keys hidden, issuer=" + issuer + "]";
        }
    }
}
