package com.bonitasoft.connectors.twilio;

import lombok.extern.slf4j.Slf4j;
import org.bonitasoft.engine.connector.AbstractConnector;
import org.bonitasoft.engine.connector.ConnectorException;
import org.bonitasoft.engine.connector.ConnectorValidationException;

import java.util.Map;

/**
 * Abstract base connector for Twilio.
 * Handles lifecycle: validate -> connect -> execute -> disconnect.
 */
@Slf4j
public abstract class AbstractTwilioConnector extends AbstractConnector {

    // Output parameter constants
    protected static final String OUTPUT_SUCCESS = "success";
    protected static final String OUTPUT_ERROR_MESSAGE = "errorMessage";

    protected TwilioConfiguration configuration;
    protected TwilioClient client;

    @Override
    public void validateInputParameters() throws ConnectorValidationException {
        try {
            this.configuration = buildConfiguration();
            validateConfiguration(this.configuration);
        } catch (IllegalArgumentException e) {
            throw new ConnectorValidationException(this, e.getMessage());
        }
    }

    @Override
    public void connect() throws ConnectorException {
        try {
            this.client = new TwilioClient(this.configuration);
            log.info("Twilio connector connected successfully");
        } catch (TwilioException e) {
            throw new ConnectorException("Failed to connect: " + e.getMessage(), e);
        }
    }

    @Override
    public void disconnect() throws ConnectorException {
        this.client = null;
    }

    @Override
    protected void executeBusinessLogic() throws ConnectorException {
        try {
            doExecute();
            setOutputParameter(OUTPUT_SUCCESS, true);
        } catch (TwilioException e) {
            log.error("Twilio connector execution failed: {}", e.getMessage(), e);
            setOutputParameter(OUTPUT_SUCCESS, false);
            setOutputParameter(OUTPUT_ERROR_MESSAGE, e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error in Twilio connector: {}", e.getMessage(), e);
            setOutputParameter(OUTPUT_SUCCESS, false);
            setOutputParameter(OUTPUT_ERROR_MESSAGE, "Unexpected error: " + e.getMessage());
        }
    }

    protected abstract void doExecute() throws TwilioException;

    protected abstract TwilioConfiguration buildConfiguration();

    /**
     * Validates connection parameters common to all operations.
     * Subclasses should call super.validateConfiguration() and add operation-specific validation.
     */
    protected void validateConfiguration(TwilioConfiguration config) {
        if (config.getAccountSid() == null || config.getAccountSid().isBlank()) {
            throw new IllegalArgumentException("accountSid is mandatory");
        }
        if (!config.getAccountSid().startsWith("AC")) {
            throw new IllegalArgumentException("accountSid must start with 'AC'");
        }
        if (config.getAuthToken() == null || config.getAuthToken().isBlank()) {
            throw new IllegalArgumentException("authToken is mandatory");
        }
    }

    protected String readStringInput(String name) {
        Object value = getInputParameter(name);
        return value != null ? value.toString() : null;
    }

    protected String readStringInput(String name, String defaultValue) {
        String value = readStringInput(name);
        return (value != null && !value.isBlank()) ? value : defaultValue;
    }

    protected Boolean readBooleanInput(String name, boolean defaultValue) {
        Object value = getInputParameter(name);
        return value != null ? (Boolean) value : defaultValue;
    }

    protected Integer readIntegerInput(String name, int defaultValue) {
        Object value = getInputParameter(name);
        return value != null ? ((Number) value).intValue() : defaultValue;
    }

    /**
     * Exposes output parameters for testing. Package-visible.
     */
    Map<String, Object> getOutputs() {
        return getOutputParameters();
    }
}
