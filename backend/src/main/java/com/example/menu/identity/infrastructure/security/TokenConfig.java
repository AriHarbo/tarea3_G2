
package com.example.menu.identity.infrastructure.security;

import com.example.menu.shared.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.util.Base64;

/** Configures the cryptographic token service. */
@Configuration(proxyBeanMethods = false)
public class TokenConfig {

    @Bean
    public JweTokenService jweTokenService(AppProperties properties)
            throws Exception {

        AppProperties.Token token = properties.token();

        if (!"ascweb".equals(token.issuer())) {
            throw new IllegalStateException("Invalid token issuer");
        }

        Base64.Decoder decoder = Base64.getDecoder();

        byte[] publicKeyBytes = decoder.decode(token.publicKey());
        byte[] encryptionKey = decoder.decode(token.encryptionKey());

        KeyFactory keyFactory = KeyFactory.getInstance("RSA");

        RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(
                new X509EncodedKeySpec(publicKeyBytes)
        );

        return new JweTokenService(
                publicKey,
                encryptionKey,
                Clock.systemUTC()
        );
    }
}
