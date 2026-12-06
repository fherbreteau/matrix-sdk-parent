# Custom event content

The SDK maps raw event content into typed Java objects with `EventMapper`. Applications and add-on modules can register custom event types through the `EventTypeProvider` service provider interface. Registration lets SDK event mapping understand custom content; it does not change homeserver behavior or publish the event definition to other clients.

## Define a content model

Implement `EventContent` for a custom event. Use a record with component names that match the JSON keys. Keep the model independent of JSON-library annotations; the configured codec performs the conversion.

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

public record AcmeAlert(String message, Integer severity) implements EventContent {
    public static final String TYPE = "com.acme.alert";

    @Override
    public String eventType() {
        return TYPE;
    }
}
```

`severity` is nullable so content that omits it can still be decoded. Choose types that match the event schema, and preserve unknown JSON properties in your model if your codec/model strategy supports that requirement; the SDK does not automatically retain unmodeled fields of a successfully mapped custom record.

## Register the event type

Implement `EventTypeProvider` and register the type-to-class mapping. Publish the provider's fully qualified class name in the service descriptor `META-INF/services/io.github.fherbreteau.matrix_client.model.events.EventTypeProvider` in your application or extension JAR:

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.EventTypeProvider;

public final class AcmeEventTypes implements EventTypeProvider {
    @Override
    public void register(EventRegister register) {
        register.registerEvent(AcmeAlert.TYPE, AcmeAlert.class);
    }
}
```

The service descriptor contains one provider class name per line:

```text
example.AcmeEventTypes
```

The SDK loads event-type providers with `ServiceLoader` when it constructs the event mapper. Package the descriptor at the exact path above. Keep custom event types unique: conflicting registrations fail rather than silently replacing an existing mapping. Providers must be available on the runtime classpath before building/using the client; adding mappings later is not supported.

## Read mapped content

```java
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import example.AcmeAlert;

EventContent content = client.eventMapper().map(event.type(), event.content());
if (content instanceof AcmeAlert alert) {
    System.out.println(alert.message());
}
```

Events that do not match a registered type continue to map to `UnknownEventContent`, which carries the original type and raw content. If conversion fails because content does not fit the model, the mapper also returns `UnknownEventContent`; handle that case rather than assuming a custom model is always produced.

## Custom message subtypes

For custom `m.room.message` `msgtype` values, use the specialized message registry instead of registering a second event-type mapping. Implement `RoomMessage` and call `register.registerMessage("com.acme.message", YourMessage.class)`, where the first argument is the `msgtype` discriminator. To support a different event type that uses the room-message discriminator mechanism, use the overload `register.registerMessage(eventType, messageType, YourMessage.class)`. The message model must expose the corresponding Matrix message structure, including its `msgtype` field as expected by the SDK's model conversion.

## Limitations

- Registration is global to the SDK event-mapper construction, not per `MatrixClient`; providers are discovered from the runtime classpath.
- A custom event content class must be deserializable by the selected `JsonCodec`. Provider support for generic types and unknown properties depends on that codec.
- This mechanism adds typed event content only. It does not add custom homeserver endpoints, alter event transmission, or provide local room-state storage.
- Keep the raw content available when forward compatibility matters; a registered type with incompatible content falls back to `UnknownEventContent`.
