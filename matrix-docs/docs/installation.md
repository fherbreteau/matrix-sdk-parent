# Installation

!!! warning "Not released yet"
    No version of the SDK has been published to Maven Central yet. The snippet below shows the coordinates the first
    release will use.

## Requirements

- Java 21 or later.
- A homeserver implementing version 1.10 or later of the Matrix specification.

## Maven

```xml
<dependency>
  <groupId>io.github.fherbreteau</groupId>
  <artifactId>matrix-core</artifactId>
  <version>1.0.0</version>
</dependency>
```

The SDK also needs one JSON codec module and one HTTP transport module on the classpath. They are not available yet.
