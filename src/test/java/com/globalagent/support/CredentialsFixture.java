package com.globalagent.support;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * Builds a syntactically valid Google service-account JSON (with a freshly
 * generated RSA key) so credential-parsing code paths can be exercised offline.
 */
public final class CredentialsFixture {

    private CredentialsFixture() {
    }

    public static String validServiceAccountBase64() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        String encodedKey = Base64.getMimeEncoder(64, new byte[]{'\n'})
                .encodeToString(pair.getPrivate().getEncoded())
                .replace("\n", "\\n");
        String pem = "-----BEGIN PRIVATE KEY-----\\n" + encodedKey + "\\n-----END PRIVATE KEY-----";

        String json = "{\"type\": \"service_account\","
                + "\"project_id\": \"test-project\","
                + "\"private_key_id\": \"key-id\","
                + "\"private_key\": \"" + pem + "\","
                + "\"client_email\": \"test@test-project.iam.gserviceaccount.com\","
                + "\"client_id\": \"123456789\","
                + "\"token_uri\": \"https://oauth2.googleapis.com/token\"}";

        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}