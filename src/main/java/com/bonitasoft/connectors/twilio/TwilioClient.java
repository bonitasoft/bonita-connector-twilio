package com.bonitasoft.connectors.twilio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * API client facade for Twilio connector.
 * Uses java.net.http.HttpClient with Basic Auth (Base64(accountSid:authToken)).
 * Twilio REST API uses form-urlencoded POST bodies and returns JSON responses.
 */
@Slf4j
public class TwilioClient {

    private static final String MESSAGING_BASE_URL = "https://api.twilio.com/2010-04-01";
    private static final String VERIFY_BASE_URL = "https://verify.twilio.com/v2";
    private static final String LOOKUP_BASE_URL = "https://lookups.twilio.com/v2";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final TwilioConfiguration configuration;
    private final HttpClient httpClient;
    private final String authHeader;
    private final RetryPolicy retryPolicy;

    public TwilioClient(TwilioConfiguration configuration) throws TwilioException {
        this.configuration = configuration;
        this.retryPolicy = new RetryPolicy(configuration.getMaxRetries());

        String credentials = configuration.getAccountSid() + ":" + configuration.getAuthToken();
        this.authHeader = "Basic " + Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8));

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(configuration.getConnectTimeout()))
                .build();

        log.debug("TwilioClient initialized for account {}", configuration.getAccountSid());
    }

    // Visible for testing
    TwilioClient(TwilioConfiguration configuration, HttpClient httpClient, String authHeader, RetryPolicy retryPolicy) {
        this.configuration = configuration;
        this.httpClient = httpClient;
        this.authHeader = authHeader;
        this.retryPolicy = retryPolicy;
    }

    /**
     * Send an SMS message.
     */
    public SendSmsResult sendSms(String to, String from, String body, String statusCallback)
            throws TwilioException {
        return retryPolicy.execute(() -> {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("To", to);
            params.put("From", from);
            params.put("Body", body);
            if (statusCallback != null && !statusCallback.isBlank()) {
                params.put("StatusCallback", statusCallback);
            }

            String url = MESSAGING_BASE_URL + "/Accounts/" + configuration.getAccountSid() + "/Messages.json";
            JsonNode json = doPost(url, params);

            return new SendSmsResult(
                    json.path("sid").asText(null),
                    json.path("status").asText(null)
            );
        });
    }

    /**
     * Send a verification code via Twilio Verify.
     */
    public SendVerificationResult sendVerification(String to, String channel, String verifyServiceSid)
            throws TwilioException {
        return retryPolicy.execute(() -> {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("To", to);
            params.put("Channel", channel);

            String url = VERIFY_BASE_URL + "/Services/" + verifyServiceSid + "/Verifications";
            JsonNode json = doPost(url, params);

            return new SendVerificationResult(
                    json.path("sid").asText(null),
                    json.path("status").asText(null)
            );
        });
    }

    /**
     * Check a verification code.
     */
    public CheckVerificationResult checkVerification(String to, String code, String verifyServiceSid)
            throws TwilioException {
        return retryPolicy.execute(() -> {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("To", to);
            params.put("Code", code);

            String url = VERIFY_BASE_URL + "/Services/" + verifyServiceSid + "/VerificationCheck";
            JsonNode json = doPost(url, params);

            String status = json.path("status").asText(null);
            boolean isValid = "approved".equals(status);

            return new CheckVerificationResult(status, isValid);
        });
    }

    /**
     * Get the status of a previously sent message.
     */
    public GetMessageStatusResult getMessageStatus(String messageSid) throws TwilioException {
        return retryPolicy.execute(() -> {
            String url = MESSAGING_BASE_URL + "/Accounts/" + configuration.getAccountSid()
                    + "/Messages/" + messageSid + ".json";
            JsonNode json = doGet(url);

            Integer errorCode = json.has("error_code") && !json.get("error_code").isNull()
                    ? json.get("error_code").asInt() : null;

            return new GetMessageStatusResult(
                    json.path("status").asText(null),
                    errorCode,
                    json.path("date_sent").asText(null)
            );
        });
    }

    /**
     * Make a voice call.
     */
    public MakeCallResult makeCall(String to, String from, String twimlUrl, String twimlBody, int timeout)
            throws TwilioException {
        return retryPolicy.execute(() -> {
            Map<String, String> params = new LinkedHashMap<>();
            params.put("To", to);
            params.put("From", from);
            if (twimlUrl != null && !twimlUrl.isBlank()) {
                params.put("Url", twimlUrl);
            }
            if (twimlBody != null && !twimlBody.isBlank()) {
                params.put("Twiml", twimlBody);
            }
            params.put("Timeout", String.valueOf(timeout));

            String url = MESSAGING_BASE_URL + "/Accounts/" + configuration.getAccountSid() + "/Calls.json";
            JsonNode json = doPost(url, params);

            return new MakeCallResult(
                    json.path("sid").asText(null),
                    json.path("status").asText(null)
            );
        });
    }

    /**
     * Lookup phone number information.
     */
    public LookupPhoneResult lookupPhone(String phoneNumber) throws TwilioException {
        return retryPolicy.execute(() -> {
            String encodedPhone = URLEncoder.encode(phoneNumber, StandardCharsets.UTF_8);
            String url = LOOKUP_BASE_URL + "/PhoneNumbers/" + encodedPhone;
            JsonNode json = doGet(url);

            String carrierName = null;
            String lineType = null;
            if (json.has("line_type_intelligence") && !json.get("line_type_intelligence").isNull()) {
                JsonNode lti = json.get("line_type_intelligence");
                carrierName = lti.path("carrier_name").asText(null);
                lineType = lti.path("type").asText(null);
            }

            boolean isValid = json.has("valid") && json.get("valid").asBoolean(false);

            return new LookupPhoneResult(
                    json.path("phone_number").asText(null),
                    json.path("country_code").asText(null),
                    carrierName,
                    lineType,
                    isValid
            );
        });
    }

    // === HTTP helpers ===

    private JsonNode doPost(String url, Map<String, String> formParams) throws TwilioException {
        String formBody = formParams.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(configuration.getReadTimeout()))
                .header("Authorization", authHeader)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody))
                .build();

        return executeRequest(request);
    }

    private JsonNode doGet(String url) throws TwilioException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(configuration.getReadTimeout()))
                .header("Authorization", authHeader)
                .GET()
                .build();

        return executeRequest(request);
    }

    private JsonNode executeRequest(HttpRequest request) throws TwilioException {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String responseBody = response.body();

            if (statusCode >= 400) {
                String errorMessage = extractErrorMessage(responseBody, statusCode);
                boolean retryable = RetryPolicy.isRetryableStatusCode(statusCode);
                throw new TwilioException(errorMessage, statusCode, retryable);
            }

            return OBJECT_MAPPER.readTree(responseBody);
        } catch (TwilioException e) {
            throw e;
        } catch (IOException e) {
            throw new TwilioException("Network error: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TwilioException("Request interrupted", e);
        }
    }

    private String extractErrorMessage(String responseBody, int statusCode) {
        try {
            JsonNode json = OBJECT_MAPPER.readTree(responseBody);
            String message = json.path("message").asText(null);
            int code = json.path("code").asInt(0);
            if (message != null) {
                return String.format("Twilio API error %d (code %d): %s", statusCode, code, message);
            }
        } catch (Exception ignored) {
            // Fall through to default message
        }
        return String.format("Twilio API error %d: %s", statusCode, responseBody);
    }

    // === Result records ===

    public record SendSmsResult(String messageSid, String messageStatus) {}
    public record SendVerificationResult(String verificationSid, String verificationStatus) {}
    public record CheckVerificationResult(String verificationStatus, boolean isValid) {}
    public record GetMessageStatusResult(String messageStatus, Integer errorCode, String dateSent) {}
    public record MakeCallResult(String callSid, String callStatus) {}
    public record LookupPhoneResult(String phoneNumber, String countryCode, String carrierName,
                                     String lineType, boolean isValid) {}
}
