# Tasks

## 1. Queue

- [ ] 1.1 Add the public queue with a bounded size; verify ordering and transaction ID reuse tests.
- [ ] 1.2 Add transient and permanent failure handling and per-room independence; verify with scripted transport tests.
- [ ] 1.3 Add shutdown; verify pending futures fail and nothing else is sent.
- [ ] 1.4 Keep the requests of the queue out of the client retry policy; verify that a 429 with a policy configured leads to one resend.

## 2. Documentation

- [ ] 2.1 Guide section, `sync-async-endpoints.md` and CHANGELOG; verify `./mvnw clean verify` passes.
