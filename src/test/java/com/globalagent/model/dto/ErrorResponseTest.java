package com.globalagent.model.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseTest {

    @Test
    void singleArgumentConstructorDefaultsStatusTo400() {
        ErrorResponse response = new ErrorResponse("something went wrong");

        assertThat(response.getMessage()).isEqualTo("something went wrong");
        assertThat(response.getStatus()).isEqualTo(400);
    }
}