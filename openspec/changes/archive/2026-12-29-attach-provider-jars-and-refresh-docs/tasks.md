## 1. Release assets

- [x] 1.1 Attach the jars of the HTTP transports and JSON codecs in `release.yml`
- [x] 1.2 Describe the release assets in `docs/ci-and-release.md` and add the `CHANGELOG.md` entry

## 2. Documentation

- [x] 2.1 Correct the provider, `/sync`, access token and codec statements of `README.md` and `matrix-docs`
- [x] 2.2 Describe the public repository in `docs/ci-and-release.md`
- [x] 2.3 Correct the implementation status in `AGENTS.md` and the architecture documents
- [x] 2.4 Rename `HttpTransport` to `Transport` in the current documents

## 3. Verification

- [x] 3.1 Package with the `release` profile, without signing, and check the files matched by the release globs
- [x] 3.2 Build the documentation site in strict mode
- [x] 3.3 Validate the change and the specifications
