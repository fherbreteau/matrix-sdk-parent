# Features not yet in the specification

A [Matrix Spec Change](https://spec.matrix.org/proposals/) (MSC) is not part of the specification until it is accepted and released. The SDK does not implement it, but an application can implement part of it. The API of the SDK may change before the first release.

## Unstable identifiers

Until a proposal is released, it names its event types, keys and endpoints with a vendor prefix, such as `org.matrix.msc0000` (a placeholder number used on this page). Using these names is your application's choice. They can change or disappear, and a homeserver or another client may not support them: keep them in constants, and read the proposal for the stable names that replace them.

## New event types and properties

- **A new type** is defined and registered like any [custom event content](custom-events.md), with the unstable identifier as its type. The same page says which kinds of type can be sent.
- **A new property of a custom content** is kept in its `otherProperties` map, if it declares one.
- **A new property of a content defined by the SDK** is also read from and written to `otherProperties`, for the models that have this component. A key containing dots or a vendor prefix cannot be a record component name, so this map is the way to carry it.

For example, to add a property to a text message:

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;

room.sendMessage(transactionId,
        new TextMessage("hi", null, null, null, null, null, Map.of("org.matrix.msc0000.mood", "happy")));
```

Sent messages are affected by a [known defect](custom-events.md#message-types): they also carry keys that the specification does not define.

## Check what the homeserver supports

`getVersions()` returns the unstable features that the server advertises, under the names that each proposal chooses. The map is `null` when the server sends none.

```java
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

VersionsResponse versions = client.getVersions();
Map<String, Boolean> features = versions.unstableFeatures();
boolean supported = features != null && Boolean.TRUE.equals(features.get("org.matrix.msc0000"));
```

## Calling an endpoint yourself

The client has no method for a proposal's endpoint and no generic request method. Your application makes the HTTP request itself, with its own HTTP client, or with a `Transport` and a `JsonCodec` of the SDK that it creates.

The request needs an access token. The client does not expose the token of a password session, so use a token that your application obtained and supplied itself, the same one it gives to `withAccessToken`.

This example uses the JDK transport and the Jackson 2 codec. It sends a `PUT` in [Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json), which events require and which refuses decimal numbers. Adapt the method and the serialization mode to the endpoint you call:

```java
package example;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;

public final class DirectRequest {
    public static String put(URI uri, String accessToken, Object body) {
        JsonCodec codec = new Jackson2JsonCodec();
        try (Transport transport = new JdkHttpTransport()) {
            Response response = transport.put(uri,
                    Map.of("Authorization", "Bearer " + accessToken, "Content-Type", "application/json"),
                    codec.serialize(body, JsonSerializationMode.CANONICAL_JSON));
            if (!response.isSuccess()) {
                throw new IllegalStateException("Request failed with status " + response.statusCode());
            }
            return response.body();
        }
    }
}
```

The URI is built by your application, which must percent-encode each path segment. For instance, this sends the [custom timeline event](custom-events.md#timeline-events) `RobotReport`, which the client cannot send:

```java
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

URI uri = URI.create(homeserver + "/_matrix/client/v3/rooms/"
        + URLEncoder.encode(roomId.toString(), StandardCharsets.UTF_8) + "/send/" + RobotReport.TYPE + "/"
        + URLEncoder.encode(transactionId, StandardCharsets.UTF_8));
DirectRequest.put(uri, accessToken, new RobotReport("Battery low"));
```

Such a request bypasses the client: errors are not turned into `MatrixException`, rate limits are not reported as `RateLimitMatrixException`, and the token is not refreshed.
