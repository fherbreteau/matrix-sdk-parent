# Custom event content

Applications and add-on modules can use event types that the SDK does not define. What the SDK can do with such a type depends on its kind:

| Kind of type | Register | Send | Read |
|---|---|---|---|
| [State event](#state-events) | Yes | `sendState` | `getStateContent` |
| [Timeline event](#timeline-events) | Yes | `sendEvent` | `EventMapper` |
| [Message type (`msgtype`)](#message-types) | Not possible | `sendMessage` with `UnknownRoomMessage` | `UnknownRoomMessage` |
| [Account data](#account-data) | Yes | `setAccountData` | `getAccountData`, then `EventMapper` |
| [To-device event](#to-device-events) | Optional | `sendToDevice` | `/sync`, then `EventMapper` |

Registering a type only tells the SDK how to decode it. It does not change the behavior of the homeserver, and other clients do not learn the definition. The API of the SDK may change before the first release.

## Define a content model

A content is a record implementing `EventContent`, or `StateEventContent` for a state event. Keep it free of JSON library annotations: the codec maps record component names to JSON keys, converting camel case to snake case. `displayLabel` is the key `display_label`.

```java
package example;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

public record RobotConfig(String displayLabel, Integer maxSpeed, Map<String, Object> otherProperties)
        implements StateEventContent {
    public static final String TYPE = "com.example.robot.config";

    @Override
    public String eventType() {
        return TYPE;
    }
}
```

- Use boxed types (`Integer`, `Boolean`) so that content omitting a value can still be decoded.
- A `null` component is not left out when the content is sent: it is written as a JSON `null`, for example `"max_speed":null`. Whatever reads the type must accept it. `otherProperties` is the exception: its entries are written as keys of the content, so a `null` map adds nothing.
- A `Map<String, Object>` component named `otherProperties` keeps the keys that no other component declares. Without it, they are lost when the content is decoded.
- State and timeline events are sent as [Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json), which refuses non-integer numbers.

The other examples of this page use these three contents, one file each:

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

public record RobotReport(String summary) implements EventContent {
    public static final String TYPE = "com.example.robot.report";

    @Override
    public String eventType() {
        return TYPE;
    }
}
```

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

public record RobotPreferences(Boolean notifyOnFailure) implements EventContent {
    public static final String TYPE = "com.example.robot.preferences";

    @Override
    public String eventType() {
        return TYPE;
    }
}
```

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventContent;

public record RobotPing(String requestId) implements EventContent {
    public static final String TYPE = "com.example.robot.ping";

    @Override
    public String eventType() {
        return TYPE;
    }
}
```

## Register the types

Implement `EventTypeProvider`:

```java
package example;

import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.EventTypeProvider;

public final class RobotEventTypes implements EventTypeProvider {
    @Override
    public void register(EventRegister register) {
        register.registerEvent(RobotConfig.TYPE, RobotConfig.class);
        register.registerEvent(RobotReport.TYPE, RobotReport.class);
        register.registerEvent(RobotPreferences.TYPE, RobotPreferences.class);
        register.registerEvent(RobotPing.TYPE, RobotPing.class);
    }
}
```

Name the provider in the file `META-INF/services/io.github.fherbreteau.matrix_client.model.events.EventTypeProvider` of your JAR, one class name per line:

```text
example.RobotEventTypes
```

The SDK loads the providers with `ServiceLoader`, through the thread context class loader, each time a client is created. A type registered twice, or already registered by the SDK, makes the client creation fail.

A content of an unregistered type, or that does not fit its model class, is read as `UnknownEventContent`, which carries the type and the raw content. Always handle that case.

## State events

```java
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

room.sendState("", new RobotConfig("Rover", 3, null));

StateEventContent content = room.getStateContent(RobotConfig.TYPE, "");
if (content instanceof RobotConfig config) {
    System.out.println(config.displayLabel());
}
```

`room` is a `RoomManagement`, for example `client.getRoomById(roomId)`.

## Timeline events

`sendEvent` sends any content that is not a state event, with the type returned by its `eventType()`. The transaction ID makes a retry idempotent: reuse it to send the same event again.

```java
import io.github.fherbreteau.matrix_client.model.EventId;

EventId eventId = room.sendEvent(transactionId, new RobotReport("Battery low"));
```

A type can be sent without registering it, as an `UnknownEventContent` holding the raw content:

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

room.sendEvent(otherTransactionId,
        new UnknownEventContent("com.example.robot.stop", Map.of("immediately", true)));
```

A `StateEventContent` is refused with `IllegalArgumentException`, and nothing is sent. State types belong to `sendState`: a content of a state type that does not implement `StateEventContent`, an `UnknownEventContent` included, is sent as a timeline event that changes no state.

Received events are read with the event mapper, whether they come from `/sync`, `getMessages` or `getEvent`:

```java
import io.github.fherbreteau.matrix_client.model.events.EventContent;

EventContent content = room.getEvent(eventId).content(client.eventMapper());
if (content instanceof RobotReport report) {
    System.out.println(report.summary());
}
```

## Message types

`RoomMessage` is a sealed interface, so an application cannot add a class for its own `msgtype`, and `registerMessage` cannot be used for it. The same applies to the algorithms of `Encrypted` and the methods of `VerificationStart`.

A received message with an unknown `msgtype` is an `UnknownRoomMessage`: it has the `msgtype` and `body`, and `otherProperties` holds the other keys.

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;

EventContent content = room.getEvent(eventId).content(client.eventMapper());
if (content instanceof UnknownRoomMessage message && "com.example.robot.move".equals(message.msgtype())) {
    Map<String, Object> properties = message.otherProperties();
    System.out.println(message.body() + " " + properties.get("com.example.distance"));
}
```

To send such a message, build an `UnknownRoomMessage` yourself. Its components are the body, the mentions, the new content, the relationship, the `msgtype` and the other properties:

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;

room.sendMessage(transactionId, new UnknownRoomMessage("Moving 2 m forward", null, null, null,
        "com.example.robot.move", Map.of("com.example.distance", 2)));
```

## Account data

Account data accepts any `EventContent`, for the user with `setAccountData` or for a room with `setRoomAccountData`. `getAccountData` and `getRoomAccountData` always return the raw content as an `UnknownEventContent`, which you map yourself:

```java
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

client.userDataManagement().setAccountData(new RobotPreferences(true));

EventContent stored = client.userDataManagement().getAccountData(RobotPreferences.TYPE);
if (stored instanceof UnknownEventContent raw
        && client.eventMapper().map(raw.type(), raw.content()) instanceof RobotPreferences preferences) {
    System.out.println(preferences.notifyOnFailure());
}
```

## To-device events

`sendToDevice` takes one content per device, `*` meaning all devices of a user. The `eventType()` of each content must equal the requested type, otherwise nothing is sent and `IllegalArgumentException` is thrown.

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

client.encryptionManagement().sendToDevice(RobotPing.TYPE, transactionId,
        Map.of(userId, Map.of(new DeviceId("*"), new RobotPing("42"))));

SyncResponse sync = client.syncClient().syncImmediate(null, null, null, since, null);
if (sync.toDevice() != null && sync.toDevice().events() != null) {
    sync.toDevice().events().forEach(event -> {
        if (event.content(client.eventMapper()) instanceof RobotPing ping) {
            System.out.println(event.sender() + " " + ping.requestId());
        }
    });
}
```

A type can be sent without registering it, as an `UnknownEventContent` holding the raw content:

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

String type = "com.example.robot.stop";
client.encryptionManagement().sendToDevice(type, transactionId,
        Map.of(userId, Map.of(new DeviceId("*"), new UnknownEventContent(type, Map.of("immediately", true)))));
```

## Other limitations

- Registration applies to every client, according to the providers visible on the classpath when it is created. Types cannot be added to an existing client.
- The SDK keeps no local room state or message history.
