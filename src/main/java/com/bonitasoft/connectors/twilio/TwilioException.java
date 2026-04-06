package com.bonitasoft.connectors.twilio;

/**
 * Typed exception for Twilio connector.
 */
public class TwilioException extends Exception {

    private final int statusCode;
    private final boolean retryable;

    public TwilioException(String message) {
        super(message);
        this.statusCode = -1;
        this.retryable = false;
    }

    public TwilioException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = -1;
        this.retryable = false;
    }

    public TwilioException(String message, int statusCode, boolean retryable) {
        super(message);
        this.statusCode = statusCode;
        this.retryable = retryable;
    }

    public TwilioException(String message, int statusCode, boolean retryable, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.retryable = retryable;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
