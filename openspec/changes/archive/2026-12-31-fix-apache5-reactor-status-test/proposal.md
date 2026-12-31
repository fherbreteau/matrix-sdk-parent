## Why

`Apache5HttpTransportTest.closesBothInjectedClientsAndCanBeClosedTwice` failed in CI on JDK 25 with `expected: ACTIVE but was: INACTIVE`, then passed on rerun.

`CloseableHttpAsyncClient.start()` of Apache HttpClient 5.7 only submits the start of the I/O reactor to an executor. The test reads the reactor status right after the transport constructor, so it can read it before the reactor has started.

## What Changes

- The test completes an asynchronous request through the injected client before it checks that the reactor is active. A response proves that the reactor threads are running, so no delay or polling is needed.
- The checks on `close()` are unchanged.

No production code or public API change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: tests of asynchronously started components must not depend on thread scheduling.

## Impact

`matrix-http-apache5` tests.
