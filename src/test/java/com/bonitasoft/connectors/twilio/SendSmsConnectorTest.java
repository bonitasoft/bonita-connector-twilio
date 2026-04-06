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
class SendSmsConnectorTest {

    @Mock
    private TwilioClient mockClient;

    private SendSmsConnector connector;

    @BeforeEach
    void setUp() {
        connector = new SendSmsConnector();
    }

    private Map<String, Object> validInputs() {
        var inputs = new HashMap<String, Object>();
        inputs.put("accountSid", "ACtest");
        inputs.put("authToken", "test-auth-token");
        inputs.put("fromNumber", "+15551234567");
        inputs.put("toNumber", "+15559876543");
        inputs.put("body", "Hello from Bonita");
        return inputs;
    }

    private void injectMockClient() throws Exception {
        var clientField = AbstractTwilioConnector.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(connector, mockClient);
    }

    @Test
    void shouldSendSmsSuccessfully() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.sendSms(anyString(), anyString(), anyString(), any()))
                .thenReturn(new TwilioClient.SendSmsResult("SM123", "queued"));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("messageSid")).isEqualTo("SM123");
        assertThat(connector.getOutputs().get("messageStatus")).isEqualTo("queued");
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
    void shouldFailWhenAccountSidDoesNotStartWithAC() {
        var inputs = validInputs();
        inputs.put("accountSid", "XXtest");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenAuthTokenMissing() {
        var inputs = validInputs();
        inputs.remove("authToken");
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
    void shouldFailWhenBodyMissing() {
        var inputs = validInputs();
        inputs.remove("body");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailOnApiError() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.sendSms(anyString(), anyString(), anyString(), any()))
                .thenThrow(new TwilioException("Twilio API error 401 (code 20003): Authenticate", 401, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
        assertThat((String) connector.getOutputs().get("errorMessage")).contains("401");
    }

    @Test
    void shouldHandleNetworkTimeout() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.sendSms(anyString(), anyString(), anyString(), any()))
                .thenThrow(new TwilioException("Network error: timeout", new java.io.IOException("timeout")));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
    }

    @Test
    void shouldApplyDefaultTimeouts() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        var configField = AbstractTwilioConnector.class.getDeclaredField("configuration");
        configField.setAccessible(true);
        var config = (TwilioConfiguration) configField.get(connector);
        assertThat(config.getConnectTimeout()).isEqualTo(30000);
        assertThat(config.getReadTimeout()).isEqualTo(60000);
    }

    @Test
    void shouldPopulateAllOutputs() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.sendSms(anyString(), anyString(), anyString(), any()))
                .thenReturn(new TwilioClient.SendSmsResult("SM456", "sent"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("messageSid")).isEqualTo("SM456");
        assertThat(outputs.get("messageStatus")).isEqualTo("sent");
        assertThat(outputs.get("success")).isEqualTo(true);
    }

    @Test
    void shouldSetErrorOutputsOnFailure() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.sendSms(anyString(), anyString(), anyString(), any()))
                .thenThrow(new TwilioException("invalid_number"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("success")).isEqualTo(false);
        assertThat(outputs.get("errorMessage")).isNotNull();
    }
}
