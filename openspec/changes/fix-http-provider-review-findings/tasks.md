# Tasks

## 1. Provider Resource Lifecycle

- [ ] 1.1 Implement and document transferred HTTP-client ownership for JDK, Apache, and OkHttp transport constructors; verify `Transport.close()` closes created and constructor-injected clients while `MatrixClient.close()` leaves explicitly injected transports open.
- [ ] 1.2 Ensure OkHttp close releases its client dispatcher executor and connection pool, and Apache close releases its closeable client; verify repeated close is safe.
- [ ] 1.3 Add lifecycle tests for all three providers covering discovered versus explicitly injected transports and constructor-injected client ownership; verify each owner boundary closes exactly the intended resources.

## 2. Apache Asynchronous Execution

- [ ] 2.1 Add the Apache async client artifact within the Apache HttpClient dependency family and use its native request API; verify Maven dependency checks and confirm no blocking common-pool bridge remains.
- [ ] 2.2 Connect returned-future cancellation to the Apache async request handle; verify cancellation stops local response processing and completes consistently.
- [ ] 2.3 Add local-server tests for async success, communication failure, response mapping, and cancellation; verify the async path matches synchronous status/header semantics.

## 3. Streaming and Charset Contract

- [ ] 3.1 Add an additive streaming request/response API without modifying the `Response` record; verify source/binary-compatible buffered constructors remain available.
- [ ] 3.2 Implement upload and download streaming in JDK, Apache, and OkHttp using native body APIs; verify caller-owned streams are consumed once and closed only by the caller.
- [ ] 3.3 Apply the agreed charset policy in Apache and OkHttp: Matrix JSON remains UTF-8, other text uses a valid declared charset, and absent/invalid charset falls back to UTF-8; verify all branches with tests.
- [ ] 3.4 Add provider tests for large media, early stream close, read failure, and cancellation cleanup; verify connections are released and no payload-sized duplicate copies are required.

## 4. Integration Verification

- [ ] 4.1 Run `./mvnw -pl matrix-http-jdk,matrix-http-apache5,matrix-http-okhttp -am test` and verify all providers and core dependencies pass the buffered and streaming tests.
- [ ] 4.2 Run targeted provider Javadocs and verify zero warnings.
- [ ] 4.3 Review transport lifecycle and streaming documentation against both implementations; verify no ownership or charset contradiction remains.
