# Compatibility

!!! note "Coming soon"
    This page will be written once the API is stable. The sections below summarize the compatibility rules already
    decided.

## Java

Java 21 or later.

## Homeservers

The SDK targets version 1.19 of the Matrix specification and supports homeservers implementing version 1.10 or later.
A feature added after version 1.10 is still sent to an older server, which may reject it; the SDK logs a warning when
the server does not advertise the version that introduced it.

## Room versions

Operations that only work in some room versions (knocking, restricted join rules, additional room creators) are
checked against the version of the room. When the room version does not support the operation, the SDK refuses it
without contacting the server, and the room has to be
[upgraded](https://spec.matrix.org/v1.19/client-server-api/#room-upgrades) to use it.

## Power levels of rooms older than version 10

Rooms older than room version 10 may hold power levels written as strings or floating-point numbers. The SDK does not
support them: such an `m.room.power_levels` content is returned as an unknown content, and the application has to read
its raw value.
