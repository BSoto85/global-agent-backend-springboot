package com.globalagent.service;

import com.globalagent.support.CredentialsFixture;
import com.google.cloud.translate.Translate;
import com.google.cloud.translate.Translation;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TranslationServiceTest {

    @Test
    void translateBeforeInitThrowsIllegalState() {
        TranslationService service = new TranslationService();

        assertThatThrownBy(() -> service.translate("hola", "en"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not initialized");
    }

    @Test
    void initSkipsWhenCredentialsNull() {
        TranslationService service = new TranslationService();
        ReflectionTestUtils.setField(service, "credentialsBase64", null);

        service.init();

        assertThat(ReflectionTestUtils.getField(service, "translate")).isNull();
    }

    @Test
    void initSkipsWhenCredentialsBlank() {
        TranslationService service = new TranslationService();
        ReflectionTestUtils.setField(service, "credentialsBase64", "   ");

        service.init();

        assertThat(ReflectionTestUtils.getField(service, "translate")).isNull();
    }

    @Test
    void initPropagatesInvalidBase64() {
        TranslationService service = new TranslationService();
        ReflectionTestUtils.setField(service, "credentialsBase64", "not base64 !!!");

        assertThatThrownBy(service::init).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void initSwallowsUnparseableCredentialsJson() {
        TranslationService service = new TranslationService();
        ReflectionTestUtils.setField(service, "credentialsBase64",
                Base64.getEncoder().encodeToString("{\"foo\": 1}".getBytes()));

        service.init();

        assertThat(ReflectionTestUtils.getField(service, "translate")).isNull();
    }

    @Test
    void initBuildsTranslateClientFromValidCredentials() throws Exception {
        TranslationService service = new TranslationService();
        ReflectionTestUtils.setField(service, "credentialsBase64", CredentialsFixture.validServiceAccountBase64());

        service.init();

        assertThat(ReflectionTestUtils.getField(service, "translate")).isNotNull();
    }

    @Test
    void translateReturnsTranslatedText() {
        TranslationService service = new TranslationService();
        Translate translateMock = mock(Translate.class);
        Translation translation = mock(Translation.class);
        when(translation.getTranslatedText()).thenReturn("hello world");
        when(translateMock.translate(anyString(), any(Translate.TranslateOption.class))).thenReturn(translation);
        ReflectionTestUtils.setField(service, "translate", translateMock);

        assertThat(service.translate("hola mundo", "en")).isEqualTo("hello world");
    }

    @Test
    void translateRethrowsClientFailure() {
        TranslationService service = new TranslationService();
        Translate translateMock = mock(Translate.class);
        when(translateMock.translate(anyString(), any(Translate.TranslateOption.class)))
                .thenThrow(new RuntimeException("quota exceeded"));
        ReflectionTestUtils.setField(service, "translate", translateMock);

        assertThatThrownBy(() -> service.translate("hola", "en"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("quota exceeded");
    }
}