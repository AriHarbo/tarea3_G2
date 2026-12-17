
package com.example.menu.identity.infrastructure.security;

import com.example.menu.identity.domain.TokenValidationException;
import com.example.menu.shared.error.ErrorCode;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.X509EncodedKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "generate.tokens", matches = "true")
class GenerateTestTokensTest {


    private static final List<String> RESOURCES = List.of(
            "establishments",
            "emission_points",
            "pos_terminals",
            "warehouses",
            "sequences"
    );

    @Test
    void generateTokens() throws Exception {

        Path backend = Files.exists(Path.of("backend", ".env"))
                ? Path.of("backend")
                : Path.of(".");

        Properties env = new Properties();

        try (var reader = Files.newBufferedReader(backend.resolve(".env"))) {
            env.load(reader);
        }

        System.out.println("ENV path: " +
                backend.resolve(".env").toAbsolutePath().normalize());

        System.out.println("Encryption key found: " +
                env.containsKey("TOKEN_ENCRYPTION_KEY"));

        System.out.println("Encryption key length: " +
                env.getProperty("TOKEN_ENCRYPTION_KEY", "").trim().length());


        Path output = backend.resolve(".env.tokens");

        if (Files.exists(output)) {
            throw new IllegalStateException("Token file already exists");
        }

        byte[] encryptionKey = Base64.getDecoder().decode(
                require(env, "TOKEN_ENCRYPTION_KEY")
        );

        String companyId = UUID.fromString(
                require(env, "TEST_COMPANY_ID")
        ).toString();

        KeyPair keys = loadOrGenerateKeys(env, backend);

        RSAPrivateKey privateKey = (RSAPrivateKey) keys.getPrivate();

        JweTokenService service = new JweTokenService(
                (RSAPublicKey) keys.getPublic(),
                encryptionKey,
                Clock.systemUTC()
        );

        List<String> admin = buildPermissions("ADMIN");
        List<String> editor = buildPermissions("EDITOR");
        List<String> reader = buildPermissions("READER");

        List<String> withoutRead = new ArrayList<>(admin);
        withoutRead.remove("configuration.establishments.read");

        Map<String, String> tokens = new LinkedHashMap<>();

        tokens.put("TOKEN_ADMIN", service.generateToken(
                buildClaims(env, "ADMIN", companyId, admin, false), privateKey));

        tokens.put("TOKEN_EDITOR", service.generateToken(
                buildClaims(env, "EDITOR", companyId, editor, false), privateKey));

        tokens.put("TOKEN_READER", service.generateToken(
                buildClaims(env, "READER", companyId, reader, false), privateKey));

        tokens.put("TOKEN_NO_PERMISSIONS", service.generateToken(
                buildClaims(env, "ADMIN", companyId, List.of(), false), privateKey));

        tokens.put("TOKEN_NO_READ", service.generateToken(
                buildClaims(env, "ADMIN", companyId, withoutRead, false), privateKey));

        tokens.put("TOKEN_EXPIRED", service.generateToken(
                buildClaims(env, "ADMIN", companyId, admin, true), privateKey));

        tokens.put("TOKEN_TAMPERED", tamperToken(
                tokens.get("TOKEN_ADMIN"), companyId, encryptionKey));

        // Verify generated tokens before exporting.
        assertEquals(20, service.validateToken(
                tokens.get("TOKEN_ADMIN")).permissions().size());

        assertEquals(15, service.validateToken(
                tokens.get("TOKEN_EDITOR")).permissions().size());

        assertEquals(5, service.validateToken(
                tokens.get("TOKEN_READER")).permissions().size());

        assertTrue(service.validateToken(
                tokens.get("TOKEN_NO_PERMISSIONS")).permissions().isEmpty());

        assertEquals(19, service.validateToken(
                tokens.get("TOKEN_NO_READ")).permissions().size());

        assertEquals(ErrorCode.TOKEN_EXPIRED,
                assertThrows(TokenValidationException.class,
                        () -> service.validateToken(
                                tokens.get("TOKEN_EXPIRED"))).errorCode());

        assertEquals(ErrorCode.UNAUTHORIZED,
                assertThrows(TokenValidationException.class,
                        () -> service.validateToken(
                                tokens.get("TOKEN_TAMPERED"))).errorCode());

        List<String> lines = new ArrayList<>();

        tokens.forEach((name, token) ->
                lines.add(name + "=" + token));

        Files.write(output, lines, StandardOpenOption.CREATE_NEW);
    }

    private static JWTClaimsSet buildClaims(
            Properties env,
            String profile,
            String companyId,
            List<String> permissions,
            boolean isExpired
    ) {
        Instant now = Instant.now();

        Instant issuedAt = isExpired
                ? now.minus(2, ChronoUnit.DAYS)
                : now;

        Instant expiresAt = isExpired
                ? now.minus(1, ChronoUnit.DAYS)
                : now.plus(30, ChronoUnit.DAYS);

        return new JWTClaimsSet.Builder()
                .issuer("ascweb")
                .subject(UUID.fromString(
                        require(env, "TEST_" + profile + "_ID")).toString())
                .jwtID(UUID.randomUUID().toString())
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .claim("username", require(env, "TEST_" + profile + "_USERNAME"))
                .claim("scope", "TENANT")
                .claim("tenant", "risoflin")
                .claim("company_id", companyId)
                .claim("modules", List.of("configuration", "accounting"))
                .claim("permissions", permissions)
                .build();
    }

    private static List<String> buildPermissions(String profile) {

        List<String> permissions = new ArrayList<>();

        for (String resource : RESOURCES) {

            String prefix = "configuration." + resource + ".";

            permissions.add(prefix + "read");

            if (!"READER".equals(profile)) {
                permissions.add(prefix + "create");
                permissions.add(prefix + "update");
            }

            if ("ADMIN".equals(profile)) {
                permissions.add(prefix + (
                        "sequences".equals(resource) ? "adjust" : "delete"
                ));
            }
        }

        return permissions;
    }

    private static KeyPair loadOrGenerateKeys(
            Properties env, Path backend
    ) throws Exception {

        String publicKey = env.getProperty("TOKEN_RSA_PUBLIC_KEY", "").trim();
        String privateKey = env.getProperty("TOKEN_RSA_PRIVATE_KEY", "").trim();

        Path keyFile = backend.resolve(".env.keys");

        if (publicKey.isEmpty() && privateKey.isEmpty() && Files.exists(keyFile)) {
            Properties savedKeys = new Properties();

            try (var reader = Files.newBufferedReader(keyFile)) {
                savedKeys.load(reader);
            }

            publicKey = require(savedKeys, "TOKEN_RSA_PUBLIC_KEY");
            privateKey = require(savedKeys, "TOKEN_RSA_PRIVATE_KEY");
        }

        if (publicKey.isEmpty() && privateKey.isEmpty()) {

            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");

            generator.initialize(2048);

            KeyPair keys = generator.generateKeyPair();

            Base64.Encoder encoder = Base64.getEncoder();

            Files.write(
                    keyFile,
                    List.of(
                            "TOKEN_RSA_PUBLIC_KEY=" +
                                    encoder.encodeToString(keys.getPublic().getEncoded()),
                            "TOKEN_RSA_PRIVATE_KEY=" +
                                    encoder.encodeToString(keys.getPrivate().getEncoded())
                    ),
                    StandardOpenOption.CREATE_NEW
            );

            return keys;
        }

        if (publicKey.isEmpty() || privateKey.isEmpty()) {
            throw new IllegalArgumentException("Both RSA keys must be configured");
        }

        KeyFactory factory = KeyFactory.getInstance("RSA");
        Base64.Decoder decoder = Base64.getDecoder();

        return new KeyPair(
                factory.generatePublic(new X509EncodedKeySpec(
                        decoder.decode(publicKey))),
                factory.generatePrivate(new PKCS8EncodedKeySpec(
                        decoder.decode(privateKey)))
        );
    }

    /** Alters a claim without signing the JWT again. */
    private static String tamperToken(
            String token,
            String companyId,
            byte[] encryptionKey
    ) throws Exception {

        JWEObject original = JWEObject.parse(token);
        original.decrypt(new DirectDecrypter(encryptionKey));

        String[] parts = original.getPayload().toString().split("\\.");

        String payload = new String(
                Base64.getUrlDecoder().decode(parts[1]),
                StandardCharsets.UTF_8
        );

        String modifiedPayload = payload.replace(
                companyId, UUID.randomUUID().toString()
        );

        String encoded = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(modifiedPayload.getBytes(StandardCharsets.UTF_8));

        String modifiedJwt = parts[0] + "." + encoded + "." + parts[2];

        JWEObject modified = new JWEObject(
                new JWEHeader.Builder(
                        JWEAlgorithm.DIR,
                        EncryptionMethod.A256GCM
                ).contentType("JWT").build(),
                new Payload(modifiedJwt)
        );

        modified.encrypt(new DirectEncrypter(encryptionKey));

        return modified.serialize();
    }

    private static String require(Properties env, String name) {

        String value = env.getProperty(name);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing configuration: " + name
            );
        }

        return value.trim();
    }
}
