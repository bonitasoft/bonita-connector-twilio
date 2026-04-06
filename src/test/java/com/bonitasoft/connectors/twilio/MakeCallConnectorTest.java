package com.bonitasoft.connectors.twilio;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.bonitasoft.engine.connector.ConnectorValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
class MakeCallConnectorTest {

    @Mock
    private TwilioClient mockClient;

    private MakeCallConnector connector;

    @BeforeEach
    void setUp() {
        connector = new MakeCallConnector();
    }

    private Map<String, Object> validInputs() {
        var inputs = new HashMap<String, Object>();
        inputs.put("accountSid", "ACtest");
        inputs.put("authToken", "test-auth-token");
        inputs.put("fromNumber", "+15551234567");
        inputs.put("toNumber", "+15559876543");
        inputs.put("twimlUrl", "https://example.com/twiml");
        return inputs;
    }

    private void injectMockClient() throws Exception {
        var clientField = AbstractTwilioConnector.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(connector, mockClient);
    }

    @Test
    void shouldMakeCallSuccessfully() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.makeCall(anyString(), anyString(), anyString(), any(), anyInt()))
                .thenReturn(new TwilioClient.MakeCallResult("CA123", "queued"));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("callSid")).isEqualTo("CA123");
        assertThat(connector.getOutputs().get("callStatus")).isEqualTo("queued");
    }

    @Test
    void shouldAcceptTwimlBodyInsteadOfUrl() throws Exception {
        var inputs = validInputs();
        inputs.remove("twimlUrl");
        inputs.put("twimlBody", "<Response><Say>Hello</Say></Response>");
        connector.setInputParameters(inputs);
        assertThatCode(() -> connector.validateInputParameters()).doesNotThrowAnyException();
    }

    @Test
    void shouldFailWhenNeitherTwimlUrlNorTwimlBody() {
        var inputs = validInputs();
        inputs.remove("twimlUrl");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenAccountSidMissing() {
        var inputs = validInputs();
        inputs.remove("accountSid");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenFromNumberMissing() {
        var inputs = validInputs();
        inputs.remove("fromNumber");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenToNumberMissing() {
        var inputs = validInputs();
        inputs.remove("toNumber");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldDefaultTimeoutTo30() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        var configField = AbstractTwilioConnector.class.getDeclaredField("configuration");
        configField.setAccessible(true);
        var config = (TwilioConfiguration) configField.get(connector);
        assertThat(config.getTimeout()).isEqualTo(30);
    }

    @Test
    void shouldFailOnApiError() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.makeCall(anyString(), anyString(), anyString(), any(), anyInt()))
                .thenThrow(new TwilioException("Invalid number", 400, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
        assertThat(connector.getOutputs().get("errorMessage")).isNotNull();
    }

    @Test
    void shouldSetErrorOutputsOnFailure() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.makeCall(anyString(), anyString(), anyString(), any(), anyInt()))
                .thenThrow(new TwilioException("error"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("success")).isEqualTo(false);
        assertThat(outputs.get("errorMessage")).isNotNull();
    }
}
