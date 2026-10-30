---
description: Write the Javadoc of classes and methods, with links to the Matrix specification
argument-hint: <file, class, package or module>
---

Based on `ai-review.md`:

Write the Javadoc of: $ARGUMENTS

Only add or improve Javadoc comments. Do not change any code, signature or behavior.

## Scope

Document every public and protected element: types, constructors, methods, record components, enum constants. Skip members of `internal` packages unless they are explicitly targeted.

## General rules

- English only.
- The first sentence is a standalone summary (it is used in the index pages).
- Describe the contract, not the implementation: what the element represents or does, accepted values, `null` handling, thread safety when relevant.
- Use `@param` for every parameter, `@return` for non-void methods, `@throws` for every exception the caller can expect, including unchecked ones such as `MatrixException` subclasses, with the condition that triggers them.
- Use `@param` on records to document their components.
- Use `{@link}` / `{@code}` for references to types, members and literals.
- Do not restate what the signature already says ("Returns the room id" on `roomId()` adds nothing; say what the id identifies or where it comes from instead).

## Matrix specification references

Use the standard `@spec` block tag (JDK 20+), so that every reference is listed on the generated "External Specifications" page:

```java
@spec <url> <title>
```

URLs always point to a **versioned** specification (`https://spec.matrix.org/v1.x/...`), never to `/latest/`, so that links and anchors stay stable. Use the reference version of the project, **v1.19** (see `ai-review.md`).

**Data model classes** (`matrix-model`): reference the specification section that defines the element — event type, request or response body, identifier grammar, enum values.

```java
/**
 * Content of an {@code m.room.member} state event, which describes the membership
 * of a user in a room.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommember m.room.member
 */
public record Member(...) { }
```

**Methods that call the homeserver** (`matrix-core`): reference the specification of **every** endpoint the method calls, with the HTTP method and path as title. Also document authentication requirements, rate limiting, and the Matrix error codes (`errcode`) mapped to `@throws`.

```java
/**
 * Synchronizes the client state with the homeserver.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
 */
SyncResponse sync(...);
```

A title must always be used with the same URL across the whole module: `javadoc` fails when one title points to two different URLs. When two sections have the same name (for example the `UnsignedData` of `/sync` and the one of `ClientEvent`), prefix the title with its context (`/sync UnsignedData`, `ClientEvent UnsignedData`).

Check every URL and anchor against the specification before using it. If an element has no matching section, or you cannot verify the anchor, do not invent one: list it in the report instead.

## Specification version of each element

The Javadoc states in which version of the Matrix specification each element appeared, so that users connected to an older homeserver know what they can use.

**Baseline: v1.10**, the minimum homeserver version supported by the SDK (see [`server-version-compatibility.md`](../../docs/architecture/server-version-compatibility.md#decisions)). An element without version information is available on every supported server. Elements added in v1.10 or earlier are not annotated.

**Elements with their own Javadoc comment** (types, methods, constructors, enum constants, fields): use the custom block tags, declared in the parent `pom.xml`:

```java
@matrix.added v1.<x>
@matrix.changed v1.<x> <what changed, one sentence>
```

- `@matrix.added`: once, for an element added after v1.10.
- `@matrix.changed`: once per version after v1.10 that changed the element in a way visible to the client (new required field, new allowed value, changed default, changed error code, changed behaviour). Clarifications and typo fixes are not changes.
- Do not use `@since` for this: `@since` is reserved for the SDK version that introduced the element.

**Parameters and record components**, which cannot carry block tags: end the `@param` description with the sentence `Added in Matrix v1.<x>.` or `Changed in Matrix v1.<x>: <what changed>.`, written exactly like this so that it can be searched.

```java
/**
 * Synchronizes the client state with the homeserver.
 *
 * @param useStateAfter whether the {@code state} of each room is computed at the end of the timeline
 *            instead of its start. Added in Matrix v1.16.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync GET /_matrix/client/v3/sync
 */
```

A method whose own version differs from the version of a parameter documents both: `@matrix.added` for the method, the sentence in the `@param` for the parameter.

**Where to find the version**, in the specification sources (tag `v1.19` of `matrix-org/matrix-spec`, local copy in `specs/matrix-spec-1.19/` when available):

1. `x-addedInMatrixVersion` and `x-changedInMatrixVersion` in the OpenAPI definitions (`data/api/client-server/`) and in the event schemas (`data/event-schemas/schema/`).
2. The `{{% added-in v="1.x" %}}` and `{{% changed-in v="1.x" %}}` shortcodes in the text (`content/`).
3. The changelogs (`content/changelog/v1.x.md`) when 1 and 2 say nothing. The annotations are not complete: for example, the `device_id` parameter of application services, added in v1.17, is only marked in the text.

If the sources do not give a version and the element does not exist in v1.10, do not guess: list it in the report.

Elements that the SDK keeps although the current specification removed them (for example `server_name` on `POST /join/{roomIdOrAlias}`, removed in v1.14) say so in their description, with the version that removed them and the element that replaces them.

## Verification

Run `./mvnw -pl <module> -am compile javadoc:javadoc` and report the actual result, including any warnings about missing comments or broken references in the documented files. The `compile` phase is required: without it, the classes of upstream modules are not on the Javadoc classpath.

If the module does not compile for reasons unrelated to the Javadoc, add `-Dmaven.compiler.failOnError=false` to still generate it, and mention the compilation errors in the report.

## Report

End with a short report in English: documented elements, specification version used, elements without a specification reference and why, elements whose Matrix version could not be determined.
