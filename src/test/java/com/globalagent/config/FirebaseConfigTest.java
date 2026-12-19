package com.globalagent.config;

import com.globalagent.support.CredentialsFixture;
import com.google.firebase.FirebaseApp;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FirebaseConfigTest {

    private FirebaseConfig configWith(String value) {
        FirebaseConfig config = new FirebaseConfig();
        ReflectionTestUtils.setField(config, "serviceAccountBase64", value);
        return config;
    }

    @Test
    void initSkipsWhenServiceAccountNull() {
        FirebaseConfig config = configWith(null);

        config.init();
    }

    @Test
    void initSkipsWhenServiceAccountBlank() {
        FirebaseConfig config = configWith("  ");

        config.init();
    }

    @Test
    void initPropagatesInvalidBase64() {
        FirebaseConfig config = configWith("not base64 !!!");

        assertThatThrownBy(config::init).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void initWrapsUnparseableCredentialsJson() {
        FirebaseConfig config = configWith(
                Base64.getEncoder().encodeToString("{\"foo\": 1}".getBytes()));

        assertThatThrownBy(config::init)
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to initialize Firebase");
    }

    @Test
    void initCreatesFirebaseAppAndSkipsSecondTime() throws Exception {
        FirebaseConfig config = configWith(CredentialsFixture.validServiceAccountBase64());

        config.init();
        assertThat(FirebaseApp.getApps()).hasSize(1);

        // Second init sees an existing app and takes the skip branch.
        configWith(CredentialsFixture.validServiceAccountBase64()).init();
        assertThat(FirebaseApp.getApps()).hasSize(1);
    }
}