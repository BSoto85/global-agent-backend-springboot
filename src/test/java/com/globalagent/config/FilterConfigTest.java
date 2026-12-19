package com.globalagent.config;

import com.globalagent.security.FirebaseAuthFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

import static org.assertj.core.api.Assertions.assertThat;

class FilterConfigTest {

    @Test
    void registersFirebaseAuthFilterWithExpectedSettings() {
        FilterConfig config = new FilterConfig();

        FilterRegistrationBean<FirebaseAuthFilter> registration = config.firebaseAuthFilter();

        assertThat(registration.getFilter()).isInstanceOf(FirebaseAuthFilter.class);
        assertThat(registration.getOrder()).isEqualTo(1);
    }
}