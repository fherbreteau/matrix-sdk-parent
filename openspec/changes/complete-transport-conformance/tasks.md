# Tasks

## 1. Transport

- [ ] 1.1 Add contract cases for the transmitted method, headers and body, and for 4xx and 5xx responses; verify they pass for every provider.
- [ ] 1.2 Add cases for connection failure, buffered asynchronous equivalence and cancellation; verify they pass repeatedly.
- [ ] 1.3 Add a concurrent-requests case checking each response matches its request; verify it passes repeatedly.

## 2. Traceability

- [ ] 2.1 Add the requirement-to-test table for `http-transports` and `json-codecs` to the TCK documentation and fill any gap found, recording the Apache scenario for cancellation during connection as covered by the provider-specific `Apache5CancellationTest`; verify every requirement has a row.
- [ ] 2.2 Add a CHANGELOG line; verify `./mvnw clean verify` passes.
