package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SendSmsConnector extends AbstractTwilioConnector {

    // Input parameter name constants
    static final String INPUT_ACCOUNT_SID = "accountSid";
    static final String INPUT_AUTH_TOKEN = "authToken";
    static final String INPUT_FROM_NUMBER = "fromNumber";
    static final String INPUT_CONNECT_TIMEOUT = "connectTimeout";
    static final String INPUT_READ_TIMEOUT = "readTimeout";
    static final String INPUT_TO_NUMBER = "toNumber";
    static final String INPUT_BODY = "body";
    static final String INPUT_STATUS_CALLBACK = "statusCallback";

    // Output parameter name constants
    static final String OUTPUT_MESSAGE_SID = "messageSid";
    static final String OUTPUT_MESSAGE_STATUS = "messageStatus";

    @Override
    protected TwilioConfiguration buildConfiguration() {
        return TwilioConfiguration.builder()
                .accountSid(readStringInput(INPUT_ACCOUNT_SID))
                .authToken(readStringInput(INPUT_AUTH_TOKEN))
                .fromNumber(readStringInput(INPUT_FROM_NUMBER))
                .connectTimeout(readIntegerInput(INPUT_CONNECT_TIMEOUT, 30000))
                .readTimeout(readIntegerInput(INPUT_READ_TIMEOUT, 60000))
                .toNumber(readStringInput(INPUT_TO_NUMBER))
                .body(readStringInput(INPUT_BODY))
                .statusCallback(readStringInput(INPUT_STATUS_CALLBACK))
                .build();
    }

    @Override
    protected void validateConfiguration(TwilioConfiguration config) {
        super.validateConfiguration(config);
        if (config.getFromNumber() == null || config.getFromNumber().isBlank()) {
            throw new IllegalArgumentException("fromNumber is mandatory");
        }
        if (config.getToNumber() == null || config.getToNumber().isBlank()) {
            throw new IllegalArgumentException("toNumber is mandatory");
        }
        if (config.getBody() == null || config.getBody().isBlank()) {
            throw new IllegalArgumentException("body is mandatory");
        }
    }

    @Override
    protected void doExecute() throws TwilioException {
        log.info("Executing SendSms connector to={}", configuration.getToNumber());

        TwilioClient.SendSmsResult result = client.sendSms(
                configuration.getToNumber(),
                configuration.getFromNumber(),
                configuration.getBody(),
                configuration.getStatusCallback()
        );

        setOutputParameter(OUTPUT_MESSAGE_SID, result.messageSid());
        setOutputParameter(OUTPUT_MESSAGE_STATUS, result.messageStatus());

        log.info("SendSms connector executed successfully, sid={}", result.messageSid());
    }
}
