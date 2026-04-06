package com.bonitasoft.connectors.twilio;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RetryPolicyTest {

    @Test
    void shouldSucceedWithoutRetry() throws Exception {
        var policy = new RetryPolicy(3);
        String result = policy.execute(() -> "ok");
        assertThat(result).isEqualTo("ok");
    }

    @Test
    void shouldRetryOnRetryableException() throws Exception {
        var counter = new int[]{0};
        var policy = new TestRetryPolicy(3);
        String result = policy.execute(() -> {
            counter[0]++;
            if (counter[0] < 2) {
                throw new TwilioException("rate limited", 429, true);
            }
            return "ok";
        });
        assertThat(result).isEqualTo("ok");
        assertThat(counter[0]).isEqualTo(2);
    }

    @Test
    void shouldNotRetryOnNonRetryableException() {
        var policy = new TestRetryPolicy(3);
        assertThatThrownBy(() -> policy.execute(() -> {
            throw new TwilioException("auth error", 401, false);
        })).isInstanceOf(TwilioException.class).hasMessageContaining("auth error");
    }

    @Test
    void shouldExhaustRetriesAndThrow() {
        var policy = new TestRetryPolicy(2);
        assertThatThrownBy(() -> policy.execute(() -> {
            throw new TwilioException("server error", 500, true);
        })).isInstanceOf(TwilioException.class);
    }

    @Test
    void shouldCalculateExponentialWait() {
        var policy = new RetryPolicy(5);
        long wait0 = policy.calculateWait(0);
        long wait1 = policy.calculateWait(1);
        // wait should increase with attempt (though jitter adds randomness)
        // Base: 1000 * 2^attempt, so attempt 0 = 1000, attempt 1 = 2000
        assertThat(wait0).isBetween(1000L, 1500L);
        assertThat(wait1).isBetween(2000L, 3000L);
    }

    @Test
    void shouldCapWaitAtMax() {
        var policy = new RetryPolicy(10);
        // Attempt 10 would be 1000 * 2^10 = 1024000, capped at 64000
        long wait = policy.calculateWait(10);
        assertThat(wait).isLessThanOrEqualTo(96000L); // 64000 + up to 32000 jitter
    }

    @Test
    void shouldIdentifyRetryableStatusCodes() {
        assertThat(RetryPolicy.isRetryableStatusCode(429)).isTrue();
        assertThat(RetryPolicy.isRetryableStatusCode(500)).isTrue();
        assertThat(RetryPolicy.isRetryableStatusCode(502)).isTrue();
        assertThat(RetryPolicy.isRetryableStatusCode(503)).isTrue();
        assertThat(RetryPolicy.isRetryableStatusCode(400)).isFalse();
        assertThat(RetryPolicy.isRetryableStatusCode(401)).isFalse();
        assertThat(RetryPolicy.isRetryableStatusCode(404)).isFalse();
    }

    @Test
    void shouldWrapUnexpectedExceptions() {
        var policy = new TestRetryPolicy(3);
        assertThatThrownBy(() -> policy.execute(() -> {
            throw new RuntimeException("unexpected");
        })).isInstanceOf(TwilioException.class).hasMessageContaining("Unexpected error");
    }

    /**
     * RetryPolicy subclass that skips sleep for testing.
     */
    private static class TestRetryPolicy extends RetryPolicy {
        TestRetryPolicy(int maxRetries) {
            super(maxRetries);
        }

        @Override
        void sleep(long millis) {
            // no-op for tests
        }
    }
}
