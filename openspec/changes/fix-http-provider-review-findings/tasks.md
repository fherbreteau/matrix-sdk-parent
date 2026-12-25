# Tasks

## 1. Provider Resource Lifecycle

- [x] 1.1 Implement and document transferred HTTP-client ownership for JDK, Apache, and OkHttp transport constructors; verify `Transport.close()` closes created and constructor-injected clients while `MatrixClient.close()` leaves explicitly injected transports open.
- [x] 1.2 Ensure OkHttp close releases its client dispatcher executor and connection pool, and Apache close releases its closeable client; verify repeated close is safe.
- [x] 1.3 Add lifecycle tests for all three providers covering discovered versus explicitly injected transports and constructor-injected client ownership; verify each owner boundary closes exactly the intended resources.

## 2. Apache Asynchronous Execution

- [x] 2.1 Use the native async client of the `httpclient5` artifact for buffered `executeAsync`, keeping the one-client constructor on a transport-owned virtual-thread executor; verify Maven dependency checks and confirm no blocking common-pool bridge remains.
- [x] 2.2 Connect returned-future cancellation to the Apache async request handle; verify cancellation stops local response processing and completes consistently.
- [x] 2.3 Add local-server tests for async success, communication failure, response mapping, and cancellation; verify the async path matches synchronous status/header semantics.

## 3. Streaming and Charset Contract

- [x] 3.1 Add an additive streaming request/response API without modifying the `Response` record; verify source/binary-compatible buffered constructors remain available.
- [x] 3.2 Implement upload and download streaming in JDK, Apache, and OkHttp using native body APIs; verify caller-owned streams are consumed once and closed only by the caller.
- [x] 3.3 Apply the agreed charset policy in Apache and OkHttp: Matrix JSON remains UTF-8, other text uses a valid declared charset, and absent/invalid charset falls back to UTF-8; verify all branches with tests.
- [x] 3.4 Add provider tests for large media, early stream close, read failure, and cancellation cleanup; verify connections are released and no payload-sized duplicate copies are required.

## 4. Integration Verification

- [x] 4.1 Run `./mvnw -pl matrix-http-jdk,matrix-http-apache5,matrix-http-okhttp -am test` and verify all providers and core dependencies pass the buffered and streaming tests.
- [x] 4.2 Run targeted provider Javadocs and verify zero warnings.
- [x] 4.3 Review transport lifecycle and streaming documentation against both implementations; verify no ownership or charset contradiction remains.

## 5. SonarCloud Findings

- [x] 5.1 Move the duplicated streamed response wrapper of Apache and OkHttp to `matrix-core` as `transport.ResponseBodyStream`, with its own tests.
- [x] 5.2 Cover the provider failure and cancellation paths in the Apache and OkHttp modules, and remove unreachable code.
- [x] 5.3 Fix the duplicated literal and the multi-invocation test lambda reported by SonarCloud.

## 6. Verification Findings and Redirects

- [x] 6.1 Add shared contract tests proving a streamed upload is not buffered and can be cancelled midway.
- [x] 6.2 Move the redirect policy to `matrix-core` as `transport.MediaRedirects` and use it in the three providers, including cancellation of a followed hop.
- [x] 6.3 Add shared contract tests for followed, refused and credential-stripped redirects, and update the transport documentation.
