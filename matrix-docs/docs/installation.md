# Installation

!!! warning "Pre-release"
    The SDK is not currently published to Maven Central. Its Maven coordinates below are available only after building
    the source repository and installing the artifacts into your local Maven repository.

## Requirements

- JDK 21 or later. The project build also runs in CI on JDK 25.
- Maven is not required separately; the repository includes the Maven Wrapper (`./mvnw`).
- A homeserver implementing Matrix Client-Server API v1.10 or later.

## Build and install from source

Clone the repository, then run this command from its root:

```bash
./mvnw -B -ntp install
```

This builds and installs the reactor modules (including `matrix-docs`) into the local Maven repository. The project version is currently `1.0.0-SNAPSHOT`; that snapshot is not available from Maven Central or another configured remote by default.

## Add the runtime modules

For an application in the same local Maven environment, add `matrix-core` and one implemented provider of each SPI. The currently implemented pair is the JDK HTTP transport and Jackson 2 JSON codec:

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

The provider artifacts depend on `matrix-core` and transitively bring in `matrix-model`; use the same SDK version for all dependencies. `matrix-http-jdk` uses the JDK HTTP client. `matrix-json-jackson2` brings in Jackson 2. Other provider modules are not currently implemented as usable providers.

After a release is published, use its released version instead of `1.0.0-SNAPSHOT` and resolve it from Maven Central. The `matrix-docs` module is documentation only and is excluded from Maven Central publication.
