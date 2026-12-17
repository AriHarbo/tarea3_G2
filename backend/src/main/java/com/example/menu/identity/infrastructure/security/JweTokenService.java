
package com.example.menu.identity.infrastructure.security;

import com.example.menu.identity.domain.TokenClaims;
import com.example.menu.identity.domain.TokenValidationException;
import com.example.menu.shared.error.ErrorCode;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Signs, encrypts and verifies nested access tokens. */
public final class JweTokenService {

    private static final String ISSUER = "ascweb";
    private static final String TENANT = "risoflin";
    private static final String SCOPE = "TENANT";
    private static final int ENCRYPTION_KEY_LENGTH = 32;
    private static final int MAX_TOKEN_LENGTH = 32768;

    private final RSAPublicKey publicKey;
    private final byte[] encryptionKey;
    private final Clock clock;

    public JweTokenService(
            RSAPublicKey publicKey,
            byte[] encryptionKey,
            Clock clock
    ) {
        this.publicKey = Objects.requireNonNull(publicKey);
        this.clock = Objects.requireNonNull(clock);

        if (encryptionKey == null || encryptionKey.length != ENCRYPTION_KEY_LENGTH) {
            throw new IllegalArgumentException(
                    "JWE encryption key must contain 32 bytes"
            );
        }

        if (publicKey.getModulus().bitLength() < 2048) {
            throw new IllegalArgumentException("RSA key must contain at least 2048 bits");
        }

        this.encryptionKey = encryptionKey.clone();
    }

    /** Creates a signed JWT and encrypts it as JWE. */
    public String generateToken(
            JWTClaimsSet claims,
            RSAPrivateKey privateKey
    ) throws JOSEException {



        SignedJWT signedJwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.RS256),
                claims
        );

        signedJwt.sign(new RSASSASigner(privateKey));

        JWEHeader header = new JWEHeader.Builder(
                JWEAlgorithm.DIR,
                EncryptionMethod.A256GCM
        )
                .contentType("JWT")
                .build();

        JWEObject jwe = new JWEObject(
                header,
                new Payload(signedJwt.serialize())
        );

        jwe.encrypt(new DirectEncrypter(encryptionKey));

        return jwe.serialize();
    }

    /** Decrypts the token and verifies its signature and claims. */
    public TokenClaims validateToken(String token) {

        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH) {
            throw invalidToken();
        }

        try {
            JWEObject jwe = JWEObject.parse(token);

            validateEncryptionHeader(jwe.getHeader());

            jwe.decrypt(new DirectDecrypter(encryptionKey));

            SignedJWT signedJwt = SignedJWT.parse(
                    jwe.getPayload().toString()
            );

            if (!JWSAlgorithm.RS256.equals(signedJwt.getHeader().getAlgorithm())) {
                throw invalidToken();
            }

            if (!signedJwt.verify(new RSASSAVerifier(publicKey))) {
                throw invalidToken();
            }

            JWTClaimsSet claims = signedJwt.getJWTClaimsSet();

            return validateClaims(claims);

        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            throw invalidToken();
        }
    }

    private void validateEncryptionHeader(JWEHeader header) {

        if (!JWEAlgorithm.DIR.equals(header.getAlgorithm())
                || !EncryptionMethod.A256GCM.equals(header.getEncryptionMethod())
                || !"JWT".equals(header.getContentType())
                || header.getCompressionAlgorithm() != null) {
            throw invalidToken();
        }
    }

    private TokenClaims validateClaims(JWTClaimsSet claims)
            throws ParseException {

        Instant now = clock.instant();

        if (!ISSUER.equals(claims.getIssuer())
                || !TENANT.equals(claims.getStringClaim("tenant"))
                || !SCOPE.equals(claims.getStringClaim("scope"))) {
            throw invalidToken();
        }

        Date expiration = claims.getExpirationTime();
        Date issuedAt = claims.getIssueTime();
        Date notBefore = claims.getNotBeforeTime();

        if (expiration == null || issuedAt == null) {
            throw invalidToken();
        }

        if (!expiration.toInstant().isAfter(now)) {
            throw new TokenValidationException(
                    ErrorCode.TOKEN_EXPIRED,
                    "Access token expired"
            );
        }

        if (issuedAt.toInstant().isAfter(now)
                || !expiration.after(issuedAt)
                || (notBefore != null && notBefore.toInstant().isAfter(now))) {
            throw invalidToken();
        }

        return new TokenClaims(
                UUID.fromString(requireClaim(claims, "sub")),
                requireClaim(claims, "username"),
                requireClaim(claims, "tenant"),
                UUID.fromString(requireClaim(claims, "company_id")),
                requireClaim(claims, "scope"),
                requireClaim(claims, "jti"),
                issuedAt.toInstant(),
                expiration.toInstant(),
                readStringSet(claims, "modules"),
                readStringSet(claims, "permissions")
        );
    }

    private static String requireClaim(
            JWTClaimsSet claims,
            String name
    ) throws ParseException {

        String value = claims.getStringClaim(name);

        if (value == null || value.isBlank()) {
            throw invalidToken();
        }

        return value;
    }

    private static Set<String> readStringSet(
            JWTClaimsSet claims,
            String name
    ) throws ParseException {

        List<String> values = claims.getStringListClaim(name);

        if (values == null
                || values.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw invalidToken();
        }

        return Set.copyOf(values);
    }

    private static TokenValidationException invalidToken() {
        return new TokenValidationException(
                ErrorCode.UNAUTHORIZED,
                "Invalid access token"
        );
    }
}
