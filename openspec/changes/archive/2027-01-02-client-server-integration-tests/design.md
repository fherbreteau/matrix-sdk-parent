# Design

## Context

See `proposal.md` - Why. Current state:

- `matrix-test` offers `@EnableMatrix`, which starts one Synapse container per distinct configuration. The extension reads the annotation with `Class.getAnnotation`, so a composed annotation is not recognized.
- Its `main` sources are subject to the 80% line coverage rule.
- The `synapse-integration` profile runs the tests with Surefire. CI runs only `verify`, without the profile. *Release* calls the *Build* workflow.
- SDK methods carry `@spec` anchors derived from the HTTP method and path of each endpoint.

## Goals / Non-Goals

**Goals:**

- Coverage claims that a machine checks.
- Test code that a later external-server mode can reuse.

**Non-Goals:**

- Exhaustive testing of error responses, parameters or homeserver behavior. Each endpoint needs at least one meaningful successful use.
- Running the whole suite on several Synapse releases. The existing version compatibility scenarios keep doing that.
- Rewriting the existing integration tests.

## Decisions

### 1. The inventory comes from the specification, not from the SDK

A text resource in `matrix-test/src/test/resources` lists method, path, status and detail for every v1.19 Client-Server endpoint. Statuses: `tested` (test class), `pending` (later step), `not-testable` (reason), `not-implemented`, `known-failure` (reason).

A Docker-free unit test validates the file and checks that every `@spec` anchor found in the `matrix-core` sources matches an entry (the anchor is computed from method and path).

Alternative: generate the list from the SDK. Rejected, because an endpoint the SDK forgot would never show. Alternative: annotations on the tests. Rejected, because they cannot list what is missing.

### 2. A recording transport verifies the claims

A test-scope decorator around the transport records the method and path of each request and matches them against the inventory templates. After a test class, the endpoints attributed to it must all have been recorded. The decorator preserves the streaming capability of the wrapped transport, so that the client behaves as without it.

The check is skipped when only part of a class runs or when one of its tests failed, to avoid a second, misleading failure.

Alternative: trust the inventory. Rejected: it goes stale silently.

### 3. One baseline configuration, one container

The baseline is what the extension already offers, plus open registration, refresh tokens and relaxed rate limits. An endpoint that needs another Synapse setting or another service is `pending`. A composed annotation in the test sources carries the baseline, and the extension is changed to resolve meta-annotations.

Open registration also needs `enable_registration_without_verification`, which the extension does not write today.

Alternative: one configuration per area. Rejected: each distinct configuration starts another container.

### 4. Tests use the SDK only

Fixtures create users with SDK registration and rooms with SDK calls. The primary pair is the JDK transport with Jackson 2, against `matrixdotorg/synapse:v1.164.1`. Raw HTTP and the Synapse admin API are not used by new tests, because another server may not offer them.

### 5. Required features are declared

Tests declare the features they need (registration, media repository). With the extension, the features come from the configuration; an external-server mode can later supply them another way. No external-server mode is built now.

### 6. Fixtures stay in the test sources

The inventory, recording transport and fixtures are test code, outside the coverage rule. Only the meta-annotation support, the registration setting and the storage of the shared server change `main`, with unit tests. The server is stored in a non-closeable holder: JUnit closes the closeable values of a store with its context, which stopped the shared container after the first class.

### 7. Cross-signing uses the JDK

Ed25519 keys and signatures come from `java.security`, over the output of `CanonicalJsonWriter`. Other key material is opaque to the server and is generated as test data.

### 8. A separate CI job in the Build workflow

A job `integration` in `build.yml`, after `build`, runs `./mvnw -B -ntp -Psynapse-integration -pl matrix-test -am verify` on JDK 21, on a GitHub-hosted runner, which provides Docker. Its actions are pinned to commit SHAs like the others, and it has a timeout. It runs the whole `matrix-test` profile, including the version compatibility scenarios and their images.

Being in `build.yml`, it also gates releases. Alternative: a separate workflow. Rejected: releases would not be gated without extra wiring. JDK 25 is left to the `build` matrix, to avoid running the containers twice.

Making the job a required check is a ruleset setting on GitHub, not part of this change.

## Risks / Trade-offs

- [Synapse checks more of the key material than assumed] -> Check the E2EE endpoints first within their group; if one needs real Olm cryptography, mark it `not-testable` with the reason.
- [An endpoint assumed to work on the baseline needs a setting, for example mutual rooms or client discovery] -> Mark it `pending` with the setting; do not extend the baseline silently.
- [Asynchronous server processing (search, user directory, notifications) makes tests flaky] -> Poll with a bounded timeout, never a fixed sleep.
- [Matching a path to the wrong template] -> Prefer the template with the most literal segments, and unit test the matcher.
- [Slow suite] -> One shared container; provider smoke limited to one short scenario.
- [The CI job is slow or flaky, for example on image pulls, and blocks releases] -> Separate job so it can be rerun alone; pinned images, bounded polling and a job timeout.
- [The job is not a required check, so a pull request can be merged while it fails] -> Document it; the maintainer can add it to the ruleset.
