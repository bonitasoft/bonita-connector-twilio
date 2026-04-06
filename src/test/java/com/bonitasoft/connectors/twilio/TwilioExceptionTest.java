package com.bonitasoft.connectors.twilio;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TwilioExceptionTest {

    @Test
    void shouldCreateWithMessageOnly() {
        var ex = new TwilioException("test error");
        assertThat(ex.getMessage()).isEqualTo("test error");
        assertThat(ex.getStatusCode()).isEqualTo(-1);
        assertThat(ex.isRetryable()).isFalse();
    }

    @Test
    void shouldCreateWithMessageAndCause() {
        var cause = new RuntimeException("root cause");
        var ex = new TwilioException("wrapped", cause);
        assertThat(ex.getMessage()).isEqualTo("wrapped");
        assertThat(ex.getCause()).isEqualTo(cause);
        assertThat(ex.getStatusCode()).isEqualTo(-1);
        assertThat(ex.isRetryable()).isFalse();
    }

    @Test
    void shouldCreateWithStatusCodeAndRetryable() {
        var ex = new TwilioException("rate limited", 429, true);
        assertThat(ex.getMessage()).isEqualTo("rate limited");
        assertThat(ex.getStatusCode()).isEqualTo(429);
        assertThat(ex.isRetryable()).isTrue();
    }

    @Test
    void shouldCreateNonRetryable() {
        var ex = new TwilioException("auth error", 401, false);
        assertThat(ex.isRetryable()).isFalse();
        assertThat(ex.getStatusCode()).isEqualTo(401);
    }
}
