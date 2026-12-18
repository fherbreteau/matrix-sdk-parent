# Generic deserialization types

Status: **accepted** (`TypeRef<T>` in `matrix-core`)
Scope: improve `matrix-core`'s `JsonCodec` deserialization contract before implementing codec modules

## Problem

`JsonCodec#deserialize(String, Class<T>)` cannot describe a parameterized target such as `List<ThirdPartyLocation>` or `Map<String, Protocol>`. Passing `List.class` or `Map.class` erases the element/value type, so `matrix-core` currently receives untyped `Object` trees and some call sites serialize each value back to JSON before deserializing it into its concrete model type.

Concrete examples include:

- `ThirdPartyManagementImpl#getProtocols`, which decodes `Map.class` and converts each value with a JSON serialize/deserialize round trip;
- `ThirdPartyManagementImpl#deserializeList`, which decodes `List.class` and repeats that round trip for every element;
- map-shaped endpoint results in `ProfileManagementImpl`, `RoomManagementImpl`, `EncryptionManagementImpl`, and `UserDataManagementImpl`, where `Map.class` is used intentionally because the key/value shape is dynamic.

The first two cases are avoidable: a codec can decode parameterized containers directly if the target type is represented without erasure. Dynamic JSON maps still need to remain supported.

Core currently requires parameterized decoding for `ThirdPartyManagementImpl#getProtocols`, `getLocations`, and `getUsers`. All bundled providers implement this path. Existing class-only third-party providers remain compatible for class-based operations; these three operations fail explicitly with `UnsupportedOperationException` when the provider has not implemented parameterized decoding. Providers must not erase the `TypeRef` and decode a raw map or list.

## Accepted design: dependency-free `TypeRef<T>` in `matrix-core`

Add a small abstract type token in the public codec package, for example:

```java
package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public abstract class TypeRef<T> {
    private final Type type;

    protected TypeRef() {
        Type parent = getClass().getGenericSuperclass();
        if (!(parent instanceof ParameterizedType parameterized)) {
            throw new IllegalStateException("TypeRef must be created with a type parameter");
        }
        type = parameterized.getActualTypeArguments()[0];
    }

    public final Type type() {
        return type;
    }
}
```

The snippet is illustrative; implementation should defensively validate that the captured type is fully resolvable and provide Javadoc for its public/protected API.

Extend `JsonCodec` with a typed overload:

```java
<T> T deserialize(String json, TypeRef<T> type);
```

Keep the existing `deserialize(String, Class<T>)` entry point for source compatibility and convenience, and retain it as the abstract compatibility method implemented by codecs. Add `deserialize(String, TypeRef<T>)` as a default method that delegates to the class method only when the captured type is a `Class<?>`; for a parameterized type, its default implementation throws `UnsupportedOperationException`. This preserves existing providers' behavior for old call sites without pretending that an erased codec can decode generic arguments.

New codec implementations must override the `TypeRef<T>` method to support generic target types. Their `Class<T>` implementation can continue decoding ordinary classes directly, or delegate via `TypeRef.of(type)`.

`TypeRef.of(Class<T>)` can be provided as a static factory backed by a concrete implementation, or the design can use `java.lang.reflect.Type` directly. The `TypeRef` form is preferred for application call sites because it preserves generic type information at compile time without requiring unchecked casts. Keep all types in `matrix-core` dependency-free; they may use only JDK reflection APIs.

`String`/`byte[]` overloads and this generic type-token overload are separate concerns. They can be implemented in one coordinated `JsonCodec` contract update, with the same type token accepted for both encodings if the byte methods are part of the change.

## Example call sites

Replace untyped collection decoding where the element type is known:

```java
List<ThirdPartyLocation> locations = codec.deserialize(body,
        new TypeRef<List<ThirdPartyLocation>>() {});

Map<String, Protocol> protocols = codec.deserialize(body,
        new TypeRef<Map<String, Protocol>>() {});
```

For nested generic structures:

```java
Map<String, List<ThirdPartyUser>> users = codec.deserialize(body,
        new TypeRef<Map<String, List<ThirdPartyUser>>>() {});
```

Use the existing `Class<T>` overload for non-parameterized types, arrays, and dynamic JSON trees. For event contents and other genuinely dynamic objects, request `Map<String, Object>` (or the existing `Map.class` until the typed API lands) and preserve nested ordered maps as required by [event-content-typing.md](./event-content-typing.md#jsoncodec-contract-model-decoding-ordered-maps-for-event-contents).

With a typed decode, `ThirdPartyManagementImpl` can remove the serialization round trips and decode the endpoint result directly into the required model collection. The same rule applies to any future endpoint where a generic type is known statically. Keep conversions through JSON only when the source is intentionally an untyped extension value and conversion is itself the required operation.

## Codec module responsibilities

Each codec module must implement the `TypeRef<T>` path using its native generic type representation:

- Jackson 2/3: convert `TypeRef.type()` to Jackson's `JavaType` and use `ObjectReader`/`ObjectMapper` with that `JavaType`;
- Gson: convert it to a `TypeToken`/`TypeAdapter`;
- JSON-B: create the corresponding `java.lang.reflect.Type`-based reader where supported, with a small compatibility adapter if its API requires one.

The shared `matrix-tck` should exercise parameterized collection decoding so all codec modules agree on:

- `List<Record>` and `Map<String, Record>`;
- nested parameterized collections;
- ordering and dynamic nested map behavior;
- malformed element failures and type mismatches;
- JSON `null` handling for containers and their values.

The token must remain a plain JDK `Type`; no Jackson, Gson, or JSON-B classes may appear in `matrix-core` or the token API. A codec must not silently ignore generic arguments or return raw maps/lists for a typed request.

## Alternative considered: expose `java.lang.reflect.Type` directly

`JsonCodec#deserialize(String, Type)` is the smallest API and directly matches what codec libraries consume. However, callers must construct parameterized types manually or use unchecked anonymous `Type` implementations. A type token gives a concise, compile-time checked call site and can still expose the captured `Type` to the codec implementation. Internally, codecs should consume the JDK `Type`, not depend on the concrete token subclass.

## Decision

The `TypeRef<T>` approach is accepted. Implement a dependency-free type token in `matrix-core`, add the generic `JsonCodec` deserialization overload, retain the existing `Class<T>` overload as a convenience path, and coordinate the SPI update across every codec module and the TCK before relying on generic decoding in core call sites. Do not add a lossy default implementation that erases the type token.

The exact public constructor/factory API and validation of unresolved type variables remain implementation details to settle when coding the token. The codec SPI update is coordinated work; this acceptance alone does not authorize beginning an isolated Jackson 2 implementation.

## Compatibility and migration

This is a public SPI change and must be made before the first JSON codec implementation is published, then implemented across all codec modules and the TCK in the same change series.

1. **Existing source code:** call sites using `Class<T>` remain unchanged. Existing providers keep implementing the existing abstract `Class<T>` method. The new default `TypeRef<T>` overload delegates only for a captured `Class<?>`; generic parameterized targets fail explicitly until that provider implements typed decoding.
2. **Serialization:** no change to serialization behavior or JSON representation.
3. **Binary compatibility:** adding a default SPI method is binary-compatible with existing provider classes. Generic decoding is unsupported by old providers until rebuilt with an override; the failure is explicit and does not return a misleading raw map/list.
4. **Extension:** `TypeRef` is deliberately a shared core abstraction used by every codec, not a Jackson-specific extension. No codec-specific extension SPI is needed.

All in-repository codecs and the TCK must still be updated together before generic type references are used in production call sites. Existing external providers remain usable for their supported `Class<T>` calls.

## Implementation sequence

1. Finalize the `TypeRef<T>` API, including `of(Class<T>)`, `of(Type)`, nested type capture, and invalid/unresolved type behavior.
2. Add the type-aware default overload to `JsonCodec`, retaining the abstract class overload; delegate only class tokens and throw for parameterized targets unless overridden.
3. Update all in-repository codec modules in the same series (Jackson 2, Jackson 3, Gson, JSON-B) and make each use its native generic type support.
4. Add shared `matrix-tck` cases for typed collections and nested generic types before relying on the API in core.
5. Replace raw generic decoding and JSON round trips in `matrix-core` where the result type is known, especially `ThirdPartyManagementImpl`, after codec implementations support the overload.
6. Keep raw-map decoding for dynamic data, including event content and profile keys.
7. Run formatting, each codec's targeted tests, the shared TCK, the `matrix-core` tests, and full reactor verification.

Do not start the Jackson 2 implementation against a placeholder method that discards generic type information. The SPI and tests should settle the type-token contract first so that the first codec implements the final behavior.
