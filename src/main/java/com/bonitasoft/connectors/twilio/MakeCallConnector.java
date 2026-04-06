package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MakeCallConnector extends AbstractTwilioConnector {

    static final String INPUT_ACCOUNT_SID = "accountSid";
    static final String INPUT_AUTH_TOKEN = "authToken";
    static final String INPUT_FROM_NUMBER = "fromNumber";
    static final String INPUT_CONNECT_TIMEOUT = "connectTimeout";
    static final String INPUT_READ_TIMEOUT = "readTimeout";
    static final String INPUT_TO_NUMBER = "toNumber";
    static final String INPUT_TWIML_URL = "twimlUrl";
    static final String INPUT_TWIML_BODY = "twimlBody";
    static final String INPUT_TIMEOUT = "timeout";

    static final String OUTPUT_CALL_SID = "callSid";
    static final String OUTPUT_CALL_STATUS = "callStatus";

    @Override
    protected TwilioConfiguration buildConfiguration() {
        return TwilioConfiguration.builder()
                .accountSid(readStringInput(INPUT_ACCOUNT_SID))
                .authToken(readStringInput(INPUT_AUTH_TOKEN))
                .fromNumber(readStringInput(INPUT_FROM_NUMBER))
                .connectTimeout(readIntegerInput(INPUT_CONNECT_TIMEOUT, 30000))
                .readTimeout(readIntegerInput(INPUT_READ_TIMEOUT, 60000))
                .toNumber(readStringInput(INPUT_TO_NUMBER))
                .twimlUrl(readStringInput(INPUT_TWIML_URL))
                .twimlBody(readStringInput(INPUT_TWIML_BODY))
                .timeout(readIntegerInput(INPUT_TIMEOUT, 30))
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
        boolean hasTwimlUrl = config.getTwimlUrl() != null && !config.getTwimlUrl().isBlank();
        boolean hasTwimlBody = config.getTwimlBody() != null && !config.getTwimlBody().isBlank();
        if (!hasTwimlUrl && !hasTwimlBody) {
            throw new IllegalArgumentException("Either twimlUrl or twimlBody must be provided");
        }
    }

    @Override
    protected void doExecute() throws TwilioException {
        log.info("Executing MakeCall connector to={}", configuration.getToNumber());

        TwilioClient.MakeCallResult result = client.makeCall(
                configuration.getToNumber(),
                configuration.getFromNumber(),
                configuration.getTwimlUrl(),
                configuration.getTwimlBody(),
                configuration.getTimeout()
        );

        setOutputParameter(OUTPUT_CALL_SID, result.callSid());
        setOutputParameter(OUTPUT_CALL_STATUS, result.callStatus());

        log.info("MakeCall connector executed successfully, sid={}", result.callSid());
    }
}
