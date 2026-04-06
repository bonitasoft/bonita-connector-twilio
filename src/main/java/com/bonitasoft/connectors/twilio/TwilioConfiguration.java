package com.bonitasoft.connectors.twilio;

import lombok.Builder;
import lombok.Data;

/**
 * Configuration for Twilio connector, holding connection and operation parameters.
 */
@Data
@Builder
public class TwilioConfiguration {

    // === Connection / Auth parameters ===
    private String accountSid;
    private String authToken;
    private String fromNumber;

    @Builder.Default
    private int connectTimeout = 30000;

    @Builder.Default
    private int readTimeout = 60000;

    // === Send SMS parameters ===
    private String toNumber;
    private String body;
    private String statusCallback;

    // === Verification parameters ===
    private String verifyServiceSid;
    private String channel;
    private String code;

    // === Get Message Status parameters ===
    private String messageSid;

    // === Make Call parameters ===
    private String twimlUrl;
    private String twimlBody;

    @Builder.Default
    private int timeout = 30;

    // === Lookup Phone parameters ===
    private String phoneNumber;

    // === Retry ===
    @Builder.Default
    private int maxRetries = 5;
}
