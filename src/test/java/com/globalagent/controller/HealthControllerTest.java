package com.globalagent.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthControllerTest {

    @Test
    void rootEndpointGreets() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new HealthController()).build();

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Welcome to Global Agent Backend Server"));
    }

    @Test
    void healthReportsMissingKeys() throws Exception {
        HealthController controller = new HealthController();
        ReflectionTestUtils.setField(controller, "anthropicKey", null);
        ReflectionTestUtils.setField(controller, "newsApiKey", null);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.anthropicKeySet").value(false))
                .andExpect(jsonPath("$.newsApiKeySet").value(false));
    }

    @Test
    void healthReportsBlankKeysAsUnset() throws Exception {
        HealthController controller = new HealthController();
        ReflectionTestUtils.setField(controller, "anthropicKey", "   ");
        ReflectionTestUtils.setField(controller, "newsApiKey", "");
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.anthropicKeySet").value(false))
                .andExpect(jsonPath("$.newsApiKeySet").value(false));
    }

    @Test
    void healthReportsPresentKeys() throws Exception {
        HealthController controller = new HealthController();
        ReflectionTestUtils.setField(controller, "anthropicKey", "sk-ant-test");
        ReflectionTestUtils.setField(controller, "newsApiKey", "news-key");
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.anthropicKeySet").value(true))
                .andExpect(jsonPath("$.newsApiKeySet").value(true));
    }
}