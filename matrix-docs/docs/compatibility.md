# Compatibility

This page describes the currently documented compatibility boundaries. The SDK is still pre-release; APIs and supported behavior may change.

## Java

Java 21 or later.

## Public model records

Public model records are part of the SDK API. Changing their components can affect source and binary compatibility:
constructors and accessors may change, and record equality and hash-code behavior depend on the component set. A protocol field
being optional does not make adding a record component automatically compatible for Java callers.

Before changing a public record, review and document:

- **Source compatibility:** whether callers constructing the record, using its canonical constructor or accessors, or relying on its components need changes.
- **Binary compatibility:** whether compiled callers depend on constructor, accessor, or other method descriptors that the change alters.
- **Equality and hash code:** whether changing the components changes equality or hash-code behavior relied on by callers.
- **Serialization compatibility:** whether JSON field names, shape, omission behavior, or decoded values change for applications or homeservers.
- **Extension strategy:** whether an existing `otherProperties` map or an extension point can carry the data. If not, consider a distinct model/response type or explicitly review the breaking change.

Prefer extension maps where the Matrix object permits unknown properties. Do not treat optional wire fields as permission to evolve Java record constructors without review; make constructor/component and serialized-shape changes visible in tests.

## Homeservers

The SDK targets version 1.19 of the Matrix specification and supports homeservers implementing version 1.10 or later.
A feature added after version 1.10 is still sent to an older server, which may reject it; the SDK logs a warning when
the server does not advertise the version that introduced it.

## Room versions

Operations that only work in some room versions (knocking, restricted join rules, additional room creators) are
checked against the version of the room. When the room version does not support the operation, the SDK does not send
it, and the room has to be [upgraded](https://spec.matrix.org/v1.19/client-server-api/#room-upgrades) to use it. To
find the version, the SDK may first read the room's `m.room.create` event or, for a new room without an explicit
`room_version`, the server capabilities.

When the version cannot be established, the request is sent. Raw contents, such as the `initial_state` of a new room,
and knocks by room alias are not checked.

## Power levels of rooms older than version 10

Rooms older than room version 10 may hold power levels written as strings or floating-point numbers. The SDK does not
support them: such an `m.room.power_levels` content is returned as an unknown content, and the application has to read
its raw value.
