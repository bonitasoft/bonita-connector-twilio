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
class CheckVerificationConnectorTest {

    @Mock
    private TwilioClient mockClient;

    private CheckVerificationConnector connector;

    @BeforeEach
    void setUp() {
        connector = new CheckVerificationConnector();
    }

    private Map<String, Object> validInputs() {
        var inputs = new HashMap<String, Object>();
        inputs.put("accountSid", "ACtest");
        inputs.put("authToken", "test-auth-token");
        inputs.put("toNumber", "+15559876543");
        inputs.put("code", "123456");
        inputs.put("verifyServiceSid", "VA1234567890abcdef1234567890abcdef");
        return inputs;
    }

    private void injectMockClient() throws Exception {
        var clientField = AbstractTwilioConnector.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(connector, mockClient);
    }

    @Test
    void shouldCheckVerificationSuccessfully() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.checkVerification(anyString(), anyString(), anyString()))
                .thenReturn(new TwilioClient.CheckVerificationResult("approved", true));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("verificationStatus")).isEqualTo("approved");
        assertThat(connector.getOutputs().get("isValid")).isEqualTo(true);
    }

    @Test
    void shouldReturnInvalidForPendingStatus() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.checkVerification(anyString(), anyString(), anyString()))
                .thenReturn(new TwilioClient.CheckVerificationResult("pending", false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("isValid")).isEqualTo(false);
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
    void shouldFailWhenToNumberMissing() {
        var inputs = validInputs();
        inputs.remove("toNumber");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenCodeMissing() {
        var inputs = validInputs();
        inputs.remove("code");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailWhenVerifyServiceSidMissing() {
        var inputs = validInputs();
        inputs.remove("verifyServiceSid");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldFailOnApiError() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.checkVerification(anyString(), anyString(), anyString()))
                .thenThrow(new TwilioException("invalid code", 404, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
        assertThat(connector.getOutputs().get("errorMessage")).isNotNull();
    }

    @Test
    void shouldSetErrorOutputsOnFailure() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.checkVerification(anyString(), anyString(), anyString()))
                .thenThrow(new TwilioException("error"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("success")).isEqualTo(false);
        assertThat(outputs.get("errorMessage")).isNotNull();
    }
}
