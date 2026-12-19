package com.globalagent;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

class GlobalAgentApplicationTest {

    @Test
    void constructorIsInstantiable() {
        assertThat(new GlobalAgentApplication()).isNotNull();
    }

    @Test
    void mainDelegatesToSpringApplication() {
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            GlobalAgentApplication.main(new String[]{"--test"});

            mocked.verify(() -> SpringApplication.run(eq(GlobalAgentApplication.class), any(String[].class)));
        }
    }
}