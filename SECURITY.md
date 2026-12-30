# Security Policy

## Reporting a vulnerability

**Do not report security vulnerabilities through public GitHub issues or pull requests.**

Report them privately:

1. **Email**: fherbreteau@gmail.com
2. **Matrix**: `@fherbreteau:matrix.org` (encrypted message preferred)

Please include the affected version or commit, the transport and codec in use, the steps to reproduce and the impact you expect.

## Supported versions

No version has been released yet: fixes are made on `main` only. From the first release:

| Version | Security updates |
|---------|------------------|
| 1.x     | Yes              |
| 0.x     | No               |

## Response process

1. **Acknowledgment** within 24 hours.
2. **Assessment** within 72 hours.
3. **Fix** of critical vulnerabilities within 7 days.
4. **Coordinated disclosure** once a fix is available, with credit to the reporter unless anonymity is requested.

## Scope

In scope: the code of this repository, for example the leak of an access token or an application service token, credentials forwarded to another origin, or a server response that makes the client consume unbounded resources.

Out of scope: vulnerabilities of a homeserver or of the Matrix protocol itself, which are reported [to the Matrix.org Foundation](https://matrix.org/security-disclosure-policy/). Vulnerabilities of a third-party library are reported to its maintainers; tell us if the SDK needs an upgrade.

The SDK does not implement end-to-end encryption: it exchanges keys and encrypted payloads with the homeserver, and the application is responsible for the cryptography and the key material.

## For users of the SDK

- Use the latest version.
- Use `https` homeserver addresses.
- Keep access tokens and application service tokens out of logs, issues and source control.

## Automated checks

CodeQL and Trivy run on pushes and pull requests to `main`, and every week ([workflow](.github/workflows/security.yml)).
