package com.globalagent.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class WebConfigTest {

    @Test
    void addsCorsMappingsWithoutError() {
        WebConfig config = new WebConfig();

        config.addCorsMappings(new CorsRegistry());
    }

    @Test
    void buildsCorsFilterBean() {
        WebConfig config = new WebConfig();

        CorsFilter filter = config.corsFilter();

        assertThat(filter).isNotNull();
    }
}