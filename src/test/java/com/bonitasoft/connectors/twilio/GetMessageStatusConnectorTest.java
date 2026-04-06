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
class GetMessageStatusConnectorTest {

    @Mock
    private TwilioClient mockClient;

    private GetMessageStatusConnector connector;

    @BeforeEach
    void setUp() {
        connector = new GetMessageStatusConnector();
    }

    private Map<String, Object> validInputs() {
        var inputs = new HashMap<String, Object>();
        inputs.put("accountSid", "ACtest");
        inputs.put("authToken", "test-auth-token");
        inputs.put("messageSid", "SM1234567890abcdef1234567890abcdef");
        return inputs;
    }

    private void injectMockClient() throws Exception {
        var clientField = AbstractTwilioConnector.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(connector, mockClient);
    }

    @Test
    void shouldGetMessageStatusSuccessfully() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.getMessageStatus(anyString()))
                .thenReturn(new TwilioClient.GetMessageStatusResult("delivered", null, "2024-01-15T10:30:00Z"));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("messageStatus")).isEqualTo("delivered");
        assertThat(connector.getOutputs().get("errorCode")).isNull();
        assertThat(connector.getOutputs().get("dateSent")).isEqualTo("2024-01-15T10:30:00Z");
    }

    @Test
    void shouldReturnErrorCodeWhenPresent() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.getMessageStatus(anyString()))
                .thenReturn(new TwilioClient.GetMessageStatusResult("failed", 30008, "2024-01-15T10:30:00Z"));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("errorCode")).isEqualTo(30008);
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
    void shouldFailWhenAuthTokenMissing() {
        var inputs = validInputs();
        inputs.remove("authToken");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenMessageSidMissing() {
        var inputs = validInputs();
        inputs.remove("messageSid");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailOnApiError() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.getMessageStatus(anyString()))
                .thenThrow(new TwilioException("Message not found", 404, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
        assertThat(connector.getOutputs().get("errorMessage")).isNotNull();
    }

    @Test
    void shouldSetErrorOutputsOnFailure() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.getMessageStatus(anyString()))
                .thenThrow(new TwilioException("error"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("success")).isEqualTo(false);
        assertThat(outputs.get("errorMessage")).isNotNull();
    }
}
