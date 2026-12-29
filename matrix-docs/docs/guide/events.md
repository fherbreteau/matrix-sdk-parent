# Events

Events retain their raw content as an ordered map, independently from typed model conversion. Obtain the client's `EventMapper` to map content on demand:

```java
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;

EventContent content = client.eventMapper().map(event.type(), event.content());
if (content instanceof Member member) {
    System.out.println(member.membership());
} else if (content instanceof UnknownEventContent) {
    System.out.println("Keep or inspect the raw event content");
}
```

The mapper uses the event-type registry and returns `UnknownEventContent` when the type is unknown or the payload cannot be represented by its model (for example after redaction or with a value outside a closed specification set). Mapping is immutable and thread-safe, but does not cache conversions.

## Custom event types

Applications can register additional event content types through the `EventTypeProvider` service-provider interface. See [custom event content](custom-events.md) for a model and registration example.

## Limitations

Custom mappings are loaded from the runtime classpath when the mapper is constructed; registration is not per-client or dynamic. Keep and process raw event content when no built-in type is suitable. The four JSON codecs of the SDK support strict Canonical JSON mode; a third-party codec that does not support it fails strict serialization explicitly.
