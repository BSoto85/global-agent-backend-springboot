package com.globalagent.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionsTest {

    @Test
    void resourceNotFoundExceptionCarriesMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("gone");

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).isEqualTo("gone");
    }

    @Test
    void unauthorizedExceptionCarriesMessage() {
        UnauthorizedException ex = new UnauthorizedException("denied");

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).isEqualTo("denied");
    }
}