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
class LookupPhoneConnectorTest {

    @Mock
    private TwilioClient mockClient;

    private LookupPhoneConnector connector;

    @BeforeEach
    void setUp() {
        connector = new LookupPhoneConnector();
    }

    private Map<String, Object> validInputs() {
        var inputs = new HashMap<String, Object>();
        inputs.put("accountSid", "ACtest");
        inputs.put("authToken", "test-auth-token");
        inputs.put("phoneNumber", "+15559876543");
        return inputs;
    }

    private void injectMockClient() throws Exception {
        var clientField = AbstractTwilioConnector.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(connector, mockClient);
    }

    @Test
    void shouldLookupPhoneSuccessfully() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.lookupPhone(anyString()))
                .thenReturn(new TwilioClient.LookupPhoneResult("+15559876543", "US", "Verizon", "mobile", true));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("phoneNumber")).isEqualTo("+15559876543");
        assertThat(connector.getOutputs().get("countryCode")).isEqualTo("US");
        assertThat(connector.getOutputs().get("carrierName")).isEqualTo("Verizon");
        assertThat(connector.getOutputs().get("lineType")).isEqualTo("mobile");
        assertThat(connector.getOutputs().get("isValid")).isEqualTo(true);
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
    void shouldFailWhenPhoneNumberMissing() {
        var inputs = validInputs();
        inputs.remove("phoneNumber");
        connector.setInputParameters(inputs);
        assertThatThrownBy(() -> connector.validateInputParameters())
                .isInstanceOf(ConnectorValidationException.class);
    }

    @Test
    void shouldHandleInvalidPhone() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.lookupPhone(anyString()))
                .thenReturn(new TwilioClient.LookupPhoneResult(null, null, null, null, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(true);
        assertThat(connector.getOutputs().get("isValid")).isEqualTo(false);
    }

    @Test
    void shouldFailOnApiError() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.lookupPhone(anyString()))
                .thenThrow(new TwilioException("Not found", 404, false));
        connector.executeBusinessLogic();
        assertThat(connector.getOutputs().get("success")).isEqualTo(false);
        assertThat(connector.getOutputs().get("errorMessage")).isNotNull();
    }

    @Test
    void shouldSetErrorOutputsOnFailure() throws Exception {
        connector.setInputParameters(validInputs());
        connector.validateInputParameters();
        injectMockClient();
        when(mockClient.lookupPhone(anyString()))
                .thenThrow(new TwilioException("error"));
        connector.executeBusinessLogic();
        var outputs = connector.getOutputs();
        assertThat(outputs.get("success")).isEqualTo(false);
        assertThat(outputs.get("errorMessage")).isNotNull();
    }
}
