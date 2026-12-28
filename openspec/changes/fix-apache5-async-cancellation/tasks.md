## 1. Regression test

- [x] 1.1 Add a test in `matrix-http-apache5` that forces the stale cancel handle and fails without the fix

## 2. Fix

- [x] 2.1 Keep the execution runtime of each request and discard its connection on cancellation

## 3. Documentation

- [x] 3.1 Update `http-transport-contract.md` and `CHANGELOG.md`

## 4. Verification

- [x] 4.1 Run the build
- [ ] 4.2 Repeat the cancellation scenarios in new JVMs on Linux
