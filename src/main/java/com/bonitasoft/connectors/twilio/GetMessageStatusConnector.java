package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetMessageStatusConnector extends AbstractTwilioConnector {

    static final String INPUT_ACCOUNT_SID = "accountSid";
    static final String INPUT_AUTH_TOKEN = "authToken";
    static final String INPUT_FROM_NUMBER = "fromNumber";
    static final String INPUT_CONNECT_TIMEOUT = "connectTimeout";
    static final String INPUT_READ_TIMEOUT = "readTimeout";
    static final String INPUT_MESSAGE_SID = "messageSid";

    static final String OUTPUT_MESSAGE_STATUS = "messageStatus";
    static final String OUTPUT_ERROR_CODE = "errorCode";
    static final String OUTPUT_DATE_SENT = "dateSent";

    @Override
    protected TwilioConfiguration buildConfiguration() {
        return TwilioConfiguration.builder()
                .accountSid(readStringInput(INPUT_ACCOUNT_SID))
                .authToken(readStringInput(INPUT_AUTH_TOKEN))
                .fromNumber(readStringInput(INPUT_FROM_NUMBER))
                .connectTimeout(readIntegerInput(INPUT_CONNECT_TIMEOUT, 30000))
                .readTimeout(readIntegerInput(INPUT_READ_TIMEOUT, 60000))
                .messageSid(readStringInput(INPUT_MESSAGE_SID))
                .build();
    }

    @Override
    protected void validateConfiguration(TwilioConfiguration config) {
        super.validateConfiguration(config);
        if (config.getMessageSid() == null || config.getMessageSid().isBlank()) {
            throw new IllegalArgumentException("messageSid is mandatory");
        }
    }

    @Override
    protected void doExecute() throws TwilioException {
        log.info("Executing GetMessageStatus connector for messageSid={}", configuration.getMessageSid());

        TwilioClient.GetMessageStatusResult result = client.getMessageStatus(
                configuration.getMessageSid()
        );

        setOutputParameter(OUTPUT_MESSAGE_STATUS, result.messageStatus());
        setOutputParameter(OUTPUT_ERROR_CODE, result.errorCode());
        setOutputParameter(OUTPUT_DATE_SENT, result.dateSent());

        log.info("GetMessageStatus connector executed successfully, status={}", result.messageStatus());
    }
}
