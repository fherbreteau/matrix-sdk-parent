package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.InteractiveAuthentication;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.AuthBody;
import io.github.fherbreteau.matrix_client.core.internal.model.DeactivateAccountResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.Add3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.ChangePasswordRequest;
import io.github.fherbreteau.matrix_client.model.account.DeactivateAccountRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;
import io.github.fherbreteau.matrix_client.model.device.DeleteDevicesRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeysUploadRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InteractiveAuthenticationTest extends ManagementTestSupport {

    private static final String PASSWORD = "m.login.password";
    private static final String DUMMY = "m.login.dummy";
    private static final DeviceId DEVICE = new DeviceId("D1");
    private static final Response UNAUTHORIZED = new Response(401, Map.of(), "challenge");
    private static final Response OK = new Response(200, Map.of(), "ok");

    private final MatrixClient client = (MatrixClient) Proxy.newProxyInstance(MatrixClient.class.getClassLoader(),
            new Class<?>[] { MatrixClient.class }, (proxy, method, arguments) -> {
                throw new AssertionError("Unexpected method call: " + method.getName());
            });

    private void challenge(String errcode, List<String> completed, String session) {
        codec.values.put(AuthenticationResponse.class,
                new AuthenticationResponse(completed, errcode, errcode == null ? null : "failed",
                        List.of(new FlowInformation(List.of(PASSWORD, DUMMY))), Map.of(DUMMY, Map.of("key", "value")),
                        session));
    }

    private InteractiveAuthentication<Void> deletion() {
        DeviceManagementImpl devices = new DeviceManagementImpl(BASE_URI, transport, codec, authentication);
        return InteractiveAuthentication.startAction(client, auth -> devices.deleteDevice(DEVICE, auth));
    }

    private AuthenticationData sentAuth() {
        return ((AuthBody) codec.serialized.getLast()).auth();
    }

    @Test
    @DisplayName("A server asking for nothing completes the flow at once")
    void completesWithoutAuthentication() {
        InteractiveAuthentication<Void> flow = deletion();

        assertThat(flow.isComplete()).isTrue();
        assertThat(flow.flows()).isEmpty();
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(flow::acknowledge);
    }

    @Test
    @DisplayName("A single stage is submitted with the session of the server")
    void submitsOneStage() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();

        assertThat(flow.isComplete()).isFalse();
        assertThat(flow.flows()).extracting(FlowInformation::stages).containsExactly(List.of(PASSWORD, DUMMY));
        assertThat(flow.completed()).isEmpty();
        assertThat(flow.params()).containsKey(DUMMY);
        assertThat(flow.session()).isEqualTo("abc");
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(flow::result);

        assertThat(flow.submit(PASSWORD, Map.of("password", "secret"))).isTrue();

        assertThat(sentAuth()).isEqualTo(new AuthenticationData(PASSWORD, "abc", Map.of("password", "secret")));
        assertThat(flow.result()).isNull();
    }

    @Test
    @DisplayName("Several stages keep the same session")
    void submitsSeveralStages() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();
        challenge(null, List.of(PASSWORD), null);
        transport.queued.add(UNAUTHORIZED);

        assertThat(flow.submit(PASSWORD, null)).isFalse();
        assertThat(flow.completed()).containsExactly(PASSWORD);
        assertThat(flow.submit(DUMMY, null)).isTrue();

        assertThat(sentAuth()).isEqualTo(new AuthenticationData(DUMMY, "abc", null));
    }

    @Test
    @DisplayName("A failed stage is reported and can be submitted again")
    void reportsFailedStage() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();
        challenge("M_FORBIDDEN", null, "abc");
        transport.queued.add(UNAUTHORIZED);

        assertThat(flow.submit(PASSWORD, null)).isFalse();
        assertThat(flow.errorCode()).isEqualTo("M_FORBIDDEN");
        assertThat(flow.errorMessage()).isEqualTo("failed");
        assertThat(flow.submit(PASSWORD, null)).isTrue();
        assertThat(flow.errorCode()).isNull();
    }

    @Test
    @DisplayName("A stage without progress nor error is reported, a pending acknowledgement is not")
    void detectsLackOfProgress() {
        challenge(null, null, "abc");
        transport.response = UNAUTHORIZED;
        InteractiveAuthentication<Void> flow = deletion();

        assertThat(flow.acknowledge()).isFalse();
        assertThat(sentAuth()).isEqualTo(new AuthenticationData(null, "abc", null));
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class)
                .isThrownBy(() -> flow.submit(PASSWORD, null));
    }

    @Test
    @DisplayName("A stage completed out of band finishes the flow on acknowledgement")
    void completesOnAcknowledgement() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();

        assertThat(flow.acknowledge()).isTrue();

        assertThat(sentAuth()).isEqualTo(new AuthenticationData(null, "abc", null));
        assertThat(flow.isComplete()).isTrue();
    }

    @Test
    @DisplayName("There is no fallback address without a session")
    void refusesFallbackAddressWithoutSession() {
        challenge(null, null, null);
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> flow.fallbackUri(DUMMY));
    }

    @Test
    @DisplayName("Errors unrelated to authentication are propagated and leave the flow usable")
    void propagatesOtherErrors() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        InteractiveAuthentication<Void> flow = deletion();
        challenge("M_FORBIDDEN", null, null);
        transport.queued.add(new Response(403, Map.of(), "error"));

        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(() -> flow.submit(PASSWORD, null));

        assertThat(flow.session()).isEqualTo("abc");
        assertThat(flow.submit(PASSWORD, null)).isTrue();
    }

    @Test
    @DisplayName("A plain error body is not read as an authentication challenge")
    void mapsPlainErrorBodies() {
        // No AuthenticationResponse is registered: decoding it fails as it does without flows.
        codec.values.put(AuthenticationResponse.class, "not a challenge");
        transport.response = new Response(401, Map.of(), "error");
        codec.values.put(ErrorBody.class, new ErrorBody("M_UNKNOWN_TOKEN", "expired", null));

        assertThatExceptionOfType(UnauthorizedMatrixException.class).isThrownBy(this::deletion)
                .isNotInstanceOf(AdditionalAuthenticationRequiredMatrixException.class);
    }

    @Test
    @DisplayName("Bulk device deletion is driven by the flow")
    void coversDeviceDeletion() {
        DeviceManagementImpl devices = new DeviceManagementImpl(BASE_URI, transport, codec, authentication);

        assertStage(InteractiveAuthentication.startAction(challenged(),
                auth -> devices.deleteDevices(new DeleteDevicesRequest(List.of(DEVICE), auth))));
    }

    @Test
    @DisplayName("Password change is driven by the flow")
    void coversPasswordChange() {
        UserManagementImpl users = new UserManagementImpl(BASE_URI, transport, codec, authentication);

        assertStage(InteractiveAuthentication.startAction(challenged(),
                auth -> users.changePassword(auth, true, "new password")));
        assertThat(((ChangePasswordRequest) codec.serialized.getLast()).auth().session()).isEqualTo("abc");
    }

    @Test
    @DisplayName("Account deactivation is driven by the flow and returns its result")
    void coversDeactivation() {
        UserManagementImpl users = new UserManagementImpl(BASE_URI, transport, codec, authentication);
        codec.values.put(DeactivateAccountResponse.class, new DeactivateAccountResponse(null));
        InteractiveAuthentication<?> flow = InteractiveAuthentication.start(challenged(),
                auth -> users.deactivateAccount(auth, false, null));

        assertStage(flow);
        assertThat(((DeactivateAccountRequest) codec.serialized.getLast()).auth().session()).isEqualTo("abc");
    }

    @Test
    @DisplayName("Registration is driven by the flow and returns its result")
    void coversRegistration() {
        UserManagementImpl users = new UserManagementImpl(BASE_URI, transport, codec, authentication);
        RegisterResponse registered = new RegisterResponse(null, null, null, null, null,
                new UserId("@alice:example.org"));
        codec.values.put(RegisterResponse.class, registered);
        InteractiveAuthentication<RegisterResponse> flow = InteractiveAuthentication.start(challenged(), auth -> users
                .registerUser(new RegisterRequest(auth, null, null, null, "password", null, null, "alice")));

        assertStage(flow);
        assertThat(flow.result()).isSameAs(registered);
    }

    @Test
    @DisplayName("Third-party identifier addition is driven by the flow")
    void coversThirdPartyAddition() {
        AccountManagementImpl account = new AccountManagementImpl(BASE_URI, transport, codec, authentication);

        assertStage(InteractiveAuthentication.startAction(challenged(),
                auth -> account.addThirdPartyIdentifier(new Add3pidRequest(auth, "secret", "sid"))));
        assertThat(((Add3pidRequest) codec.serialized.getLast()).auth().session()).isEqualTo("abc");
    }

    @Test
    @DisplayName("Cross-signing upload is driven by the flow")
    void coversCrossSigningUpload() {
        EncryptionManagementImpl encryption = new EncryptionManagementImpl(BASE_URI, transport, codec, authentication);

        assertStage(InteractiveAuthentication.startAction(challenged(),
                auth -> encryption.uploadCrossSigningKeys(new CrossSigningKeysUploadRequest(null, null, null, auth))));
        assertThat(((CrossSigningKeysUploadRequest) codec.serialized.getLast()).auth().session()).isEqualTo("abc");
    }

    @Test
    @DisplayName("The fallback address is asked to the client with the session")
    void asksTheClientForTheFallbackAddress() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        URI address = URI.create("https://matrix.example/fallback");
        MatrixClient addressed = (MatrixClient) Proxy.newProxyInstance(MatrixClient.class.getClassLoader(),
                new Class<?>[] { MatrixClient.class }, (proxy, method,
                        arguments) -> arguments[0].equals(DUMMY) && arguments[1].equals("abc") ? address : null);
        DeviceManagementImpl devices = new DeviceManagementImpl(BASE_URI, transport, codec, authentication);

        assertThat(InteractiveAuthentication.startAction(addressed, auth -> devices.deleteDevice(DEVICE, auth))
                .fallbackUri(DUMMY)).isEqualTo(address);
    }

    private MatrixClient challenged() {
        challenge(null, null, "abc");
        transport.queued.add(UNAUTHORIZED);
        transport.response = OK;
        return client;
    }

    private void assertStage(InteractiveAuthentication<?> flow) {
        assertThat(flow.isComplete()).isFalse();
        assertThat(flow.submit(PASSWORD, null)).isTrue();
    }
}
