package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SendVerificationConnector extends AbstractTwilioConnector {

    static final String INPUT_ACCOUNT_SID = "accountSid";
    static final String INPUT_AUTH_TOKEN = "authToken";
    static final String INPUT_FROM_NUMBER = "fromNumber";
    static final String INPUT_CONNECT_TIMEOUT = "connectTimeout";
    static final String INPUT_READ_TIMEOUT = "readTimeout";
    static final String INPUT_TO_NUMBER = "toNumber";
    static final String INPUT_CHANNEL = "channel";
    static final String INPUT_VERIFY_SERVICE_SID = "verifyServiceSid";

    static final String OUTPUT_VERIFICATION_SID = "verificationSid";
    static final String OUTPUT_VERIFICATION_STATUS = "verificationStatus";

    @Override
    protected TwilioConfiguration buildConfiguration() {
        return TwilioConfiguration.builder()
                .accountSid(readStringInput(INPUT_ACCOUNT_SID))
                .authToken(readStringInput(INPUT_AUTH_TOKEN))
                .fromNumber(readStringInput(INPUT_FROM_NUMBER))
                .connectTimeout(readIntegerInput(INPUT_CONNECT_TIMEOUT, 30000))
                .readTimeout(readIntegerInput(INPUT_READ_TIMEOUT, 60000))
                .toNumber(readStringInput(INPUT_TO_NUMBER))
                .channel(readStringInput(INPUT_CHANNEL, "sms"))
                .verifyServiceSid(readStringInput(INPUT_VERIFY_SERVICE_SID))
                .build();
    }

    @Override
    protected void validateConfiguration(TwilioConfiguration config) {
        super.validateConfiguration(config);
        if (config.getToNumber() == null || config.getToNumber().isBlank()) {
            throw new IllegalArgumentException("toNumber is mandatory");
        }
        if (config.getVerifyServiceSid() == null || config.getVerifyServiceSid().isBlank()) {
            throw new IllegalArgumentException("verifyServiceSid is mandatory");
        }
    }

    @Override
    protected void doExecute() throws TwilioException {
        log.info("Executing SendVerification connector to={}", configuration.getToNumber());

        TwilioClient.SendVerificationResult result = client.sendVerification(
                configuration.getToNumber(),
                configuration.getChannel(),
                configuration.getVerifyServiceSid()
        );

        setOutputParameter(OUTPUT_VERIFICATION_SID, result.verificationSid());
        setOutputParameter(OUTPUT_VERIFICATION_STATUS, result.verificationStatus());

        log.info("SendVerification connector executed successfully, sid={}", result.verificationSid());
    }
}
