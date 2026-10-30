package io.github.fherbreteau.matrix_client.core.exception;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;

public class AdditionalAuthenticationRequiredException extends UnauthorizedMatrixException {

    private final List<String> completed;
    private final List<FlowInformation> flows;
    private final Map<String, Object> params;
    private final String session;

    public AdditionalAuthenticationRequiredException(List<String> completed, List<FlowInformation> flows,
            Map<String, Object> params, String session) {
        super();
        this.completed = completed;
        this.flows = flows;
        this.params = params;
        this.session = session;
    }

    public List<String> completed() {
        return completed;
    }

    public List<FlowInformation> flows() {
        return flows;
    }

    public Map<String, Object> params() {
        return params;
    }

    public String session() {
        return session;
    }
}
