# Installation

!!! warning "Pre-release"
    The SDK is not currently published to Maven Central. Its Maven coordinates below are available from the
    [snapshot repository on GitHub Packages](#use-the-published-snapshots), or after building the source repository and
    installing the artifacts into your local Maven repository.

## Requirements

- JDK 21 or later. The project build also runs in CI on JDK 25.
- Maven is not required separately; the repository includes the Maven Wrapper (`./mvnw`).
- A homeserver implementing Matrix Client-Server API v1.10 or later.

## Build and install from source

Clone the repository, then run this command from its root:

```bash
./mvnw -B -ntp install
```

This builds and installs the reactor modules (including `matrix-docs`) into the local Maven repository. The project version is currently `1.0.0-SNAPSHOT`. Maven does not find that snapshot on Maven Central: build it as above, or [use the published snapshots](#use-the-published-snapshots).

## Use the published snapshots

Each successful build of `main` publishes its snapshot, with the source and Javadoc jars, to the GitHub Packages Maven registry of the project. GitHub Packages requires authentication even for a public repository: create a [personal access token (classic)](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-apache-maven-registry) with the `read:packages` scope, and declare it in `~/.m2/settings.xml`:

```xml
<settings>
  <servers>
    <server>
      <id>github</id>
      <username>YOUR_GITHUB_LOGIN</username>
      <password>YOUR_TOKEN</password>
    </server>
  </servers>
</settings>
```

Then add the repository, with the same `id`, to the `pom.xml` of your application:

```xml
<repositories>
  <repository>
    <id>github</id>
    <url>https://maven.pkg.github.com/fherbreteau/matrix-sdk-parent</url>
    <releases>
      <enabled>false</enabled>
    </releases>
    <snapshots>
      <enabled>true</enabled>
    </snapshots>
  </repository>
</repositories>
```

A snapshot changes with each build and gives no stability guarantee.

## Add the runtime modules

Add `matrix-core` and one provider of each SPI:

| SPI | Available providers |
|---|---|
| HTTP transport | `matrix-http-jdk`, `matrix-http-okhttp`, `matrix-http-apache5` |
| JSON codec | `matrix-json-jackson2`, `matrix-json-jackson3`, `matrix-json-gson`, `matrix-json-jsonb` |

This example uses the JDK HTTP transport and the Jackson 2 codec:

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

The provider artifacts depend on `matrix-core` and transitively bring in `matrix-model`; use the same SDK version for all dependencies. Each provider brings in its own library; `matrix-http-jdk` uses the JDK HTTP client and needs none.

After a release is published, use its released version instead of `1.0.0-SNAPSHOT` and resolve it from Maven Central. The `matrix-docs` module is documentation only and is excluded from Maven Central publication.
