package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LookupPhoneConnector extends AbstractTwilioConnector {

    static final String INPUT_ACCOUNT_SID = "accountSid";
    static final String INPUT_AUTH_TOKEN = "authToken";
    static final String INPUT_FROM_NUMBER = "fromNumber";
    static final String INPUT_CONNECT_TIMEOUT = "connectTimeout";
    static final String INPUT_READ_TIMEOUT = "readTimeout";
    static final String INPUT_PHONE_NUMBER = "phoneNumber";

    static final String OUTPUT_PHONE_NUMBER = "phoneNumber";
    static final String OUTPUT_COUNTRY_CODE = "countryCode";
    static final String OUTPUT_CARRIER_NAME = "carrierName";
    static final String OUTPUT_LINE_TYPE = "lineType";
    static final String OUTPUT_IS_VALID = "isValid";

    @Override
    protected TwilioConfiguration buildConfiguration() {
        return TwilioConfiguration.builder()
                .accountSid(readStringInput(INPUT_ACCOUNT_SID))
                .authToken(readStringInput(INPUT_AUTH_TOKEN))
                .fromNumber(readStringInput(INPUT_FROM_NUMBER))
                .connectTimeout(readIntegerInput(INPUT_CONNECT_TIMEOUT, 30000))
                .readTimeout(readIntegerInput(INPUT_READ_TIMEOUT, 60000))
                .phoneNumber(readStringInput(INPUT_PHONE_NUMBER))
                .build();
    }

    @Override
    protected void validateConfiguration(TwilioConfiguration config) {
        super.validateConfiguration(config);
        if (config.getPhoneNumber() == null || config.getPhoneNumber().isBlank()) {
            throw new IllegalArgumentException("phoneNumber is mandatory");
        }
    }

    @Override
    protected void doExecute() throws TwilioException {
        log.info("Executing LookupPhone connector for phoneNumber={}", configuration.getPhoneNumber());

        TwilioClient.LookupPhoneResult result = client.lookupPhone(
                configuration.getPhoneNumber()
        );

        setOutputParameter(OUTPUT_PHONE_NUMBER, result.phoneNumber());
        setOutputParameter(OUTPUT_COUNTRY_CODE, result.countryCode());
        setOutputParameter(OUTPUT_CARRIER_NAME, result.carrierName());
        setOutputParameter(OUTPUT_LINE_TYPE, result.lineType());
        setOutputParameter(OUTPUT_IS_VALID, result.isValid());

        log.info("LookupPhone connector executed successfully, valid={}", result.isValid());
    }
}
