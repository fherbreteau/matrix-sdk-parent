# Installation

!!! warning "Not released yet"
    No version of the SDK has been published to Maven Central yet. The snippet below shows the coordinates the first
    release will use.

## Requirements

- Java 21 or later.
- A homeserver implementing version 1.10 or later of the Matrix specification.

## Maven

The first release has not been published to Maven Central. For a local build, use the same SDK version for all modules and add the core, model, and provider modules. For example, using the currently implemented providers:

```xml
<dependency>
  <groupId>io.github.fherbreteau</groupId>
  <artifactId>matrix-core</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
<dependency>
  <groupId>io.github.fherbreteau</groupId>
  <artifactId>matrix-http-jdk</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
<dependency>
  <groupId>io.github.fherbreteau</groupId>
  <artifactId>matrix-json-jackson2</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
```

`matrix-model` is brought in transitively by these modules. To resolve snapshot artifacts, build and install the project from its repository with `./mvnw install` first. The provider modules depend on Jackson 2 only for the codec; the JDK transport uses `java.net.http`.
