## 1. Fix

- [x] 1.1 Complete an asynchronous request before the reactor status check in `Apache5HttpTransportTest`

## 2. Verification

- [x] 2.1 Reproduce the failure with a delayed reactor start, then check that the fixed test passes with it
- [x] 2.2 Run the test repeatedly and run the module build
