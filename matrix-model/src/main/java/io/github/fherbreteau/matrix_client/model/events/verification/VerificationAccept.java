package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.accept} event, which accepts a SAS verification started with
 * {@code m.key.verification.start}: it chooses the options among those of the start event and commits to the ephemeral
 * key of the device.
 *
 * @param commitment                the hash, encoded in unpadded base64, of the ephemeral public key of the device
 *                                      (encoded in unpadded base64) concatenated with the Canonical JSON of the content
 *                                      of the {@code m.key.verification.start} event; never {@code null}
 * @param hash                      the hash method chosen among those of the start event; never {@code null}
 * @param keyAgreementProtocol      the key agreement protocol chosen among those of the start event; never {@code null}
 * @param mRelatesTo                the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                                      ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param messageAuthenticationCode the message authentication code method chosen among those of the start event; never
 *                                      {@code null}
 * @param method                    the verification method, always {@code m.sas.v1} since only SAS verification is
 *                                      accepted with this event; never {@code null}. The schema requires it without
 *                                      defining it; its type follows the example of the specification.
 * @param shortAuthenticationString the SAS methods both devices understand, a subset of those of the start event; never
 *                                      {@code null}
 * @param transactionId             the identifier of the verification, the same as in the start event; required when
 *                                      sent as a to-device message, {@code null} if absent
 * @param otherProperties           the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationaccept m.key.verification.accept
 * @spec https://spec.matrix.org/v1.19/client-server-api/#short-authentication-string-sas-verification Short
 *       Authentication String (SAS) verification
 */
public record VerificationAccept(String commitment, String hash, String keyAgreementProtocol, RelatesTo mRelatesTo,
        String messageAuthenticationCode, String method, List<ShortAuthenticationString> shortAuthenticationString,
        String transactionId, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.accept";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationAccept.class);
    }

    /**
     * Creates a verification accept content.
     *
     * @param commitment                the commitment to the ephemeral key of the device
     * @param hash                      the chosen hash method
     * @param keyAgreementProtocol      the chosen key agreement protocol
     * @param mRelatesTo                the relationship to the in-room request, or {@code null}
     * @param messageAuthenticationCode the chosen message authentication code method
     * @param method                    the verification method
     * @param shortAuthenticationString the SAS methods both devices understand
     * @param transactionId             the identifier of the verification, or {@code null}
     * @param otherProperties           the other keys of the content
     * @throws NullPointerException if {@code commitment}, {@code hash}, {@code keyAgreementProtocol},
     *                                  {@code messageAuthenticationCode}, {@code method} or
     *                                  {@code shortAuthenticationString} is {@code null}
     */
    public VerificationAccept {
        requireNonNull(commitment);
        requireNonNull(hash);
        requireNonNull(keyAgreementProtocol);
        requireNonNull(messageAuthenticationCode);
        requireNonNull(method);
        shortAuthenticationString = ModelValues.immutableValue(requireNonNull(shortAuthenticationString));
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
