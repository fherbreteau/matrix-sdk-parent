package io.github.fherbreteau.matrix_client.model.events.ephemeral;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.time.Instant;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.receipt} ephemeral event, which tells which events users have acknowledged.
 * <p>
 * The content has no fixed key: it maps the ID of each acknowledged event to its receipts, grouped by receipt type,
 * then by user. A receipt is an "up to" marker: it acknowledges the event and every event before it. The receipts of an
 * {@code m.receipt} event are deltas: a client replaces an older receipt with a newer one of the same user, receipt
 * type and thread ID (or lack of thread ID).
 *
 * @param receipts        the entries of the content, keyed by the ID of the acknowledged event (a key starting with
 *                            {@code $}), not by an ID of the receipt itself; never {@code null} once decoded, possibly
 *                            empty
 * @param otherProperties the keys of the content that are not event IDs, which the specification does not allow; never
 *                            {@code null} once decoded, normally empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mreceipt m.receipt
 * @spec https://spec.matrix.org/v1.19/client-server-api/#receipts Receipts
 */
public record Receipt(Map<EventId, EventReceipts> receipts, Map<String, Object> otherProperties)
        implements EventContent {
    /** Creates a Receipt value. */
    public Receipt {
        receipts = ModelValues.immutableValue(receipts);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.receipt";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Receipt.class);
    }

    /** Receipt type of a public read receipt: {@value}. */
    public static final String READ = "m.read";

    /** Receipt type of a private read receipt, only sent to the user who sent it: {@value}. */
    public static final String READ_PRIVATE = "m.read.private";

    /** Thread ID of the receipts that apply to the main timeline of the room, outside every thread: {@value}. */
    public static final String MAIN_THREAD = "main";

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }

    /**
     * Receipts of one event, grouped by receipt type and keyed by the user who sent the receipt.
     *
     * @param mRead        the public read receipts ({@code m.read}), keyed by the user who sent them; {@code null} if
     *                         absent
     * @param mReadPrivate the private read receipts ({@code m.read.private}), keyed by the user who sent them; should
     *                         only ever hold the current user; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mreceipt m.receipt
     */
    public record EventReceipts(Map<UserId, UserReceipt> mRead, Map<UserId, UserReceipt> mReadPrivate) {
        /** Creates a EventReceipts value. */
        public EventReceipts {
            mRead = ModelValues.immutableValue(mRead);
            mReadPrivate = ModelValues.immutableValue(mReadPrivate);
        }

    }

    /**
     * Receipt sent by one user for one event.
     *
     * @param threadId the thread the receipt applies to: the event ID of the thread root, or
     *                     {@link Receipt#MAIN_THREAD} for the main timeline; {@code null} for an unthreaded receipt,
     *                     the specification default, which applies to the whole room
     * @param ts       the time the receipt was sent at; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mreceipt m.receipt
     * @spec https://spec.matrix.org/v1.19/client-server-api/#threaded-read-receipts Threaded read receipts
     */
    public record UserReceipt(String threadId, Instant ts) {
    }
}
