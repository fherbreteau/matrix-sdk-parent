# Synapse compatibility matrix

Which [Synapse](https://github.com/element-hq/synapse) releases advertise which versions of the Matrix specification. Synapse is the reference implementation of the specification. This matrix selects the homeserver images used by the version compatibility tests (see [server-version-compatibility.md](architecture/server-version-compatibility.md#6-tests-against-several-server-versions-with-testcontainers)).

Last checked: 2026-10-30, latest Synapse release **v1.164.1**.

## Specification version → first Synapse release

"Advertised" means listed in the `versions` field of `GET /_matrix/client/versions`. The list is unconditional: it does not depend on the server configuration.

| Specification version | First Synapse release advertising it | SDK support |
|---|---|---|
| v1.9 and earlier | before v1.107.0 | Below the minimum: refused by the SDK |
| **v1.10** | **v1.107.0** | Minimum supported version |
| v1.11 | v1.111.0 | Supported |
| v1.12 | v1.135.0 | Supported |
| v1.13 | v1.163.0 | Supported |
| v1.14 | v1.163.0 | Supported |
| v1.15 | v1.163.0 | Supported |
| v1.16 | v1.164.0 | Supported |
| v1.17 | v1.164.0 | Supported |
| v1.18 | not advertised yet | Supported, not testable with Synapse |
| v1.19 | not advertised yet | Reference version of the SDK, not testable with Synapse |

## Synapse release → highest advertised version

Synapse releases to use in the tests: the **last** release of each range (it has the most bug fixes), plus one release below the minimum.

| Synapse releases | Highest advertised version | Release to test | Purpose |
|---|---|---|---|
| up to v1.106.0 | v1.9 | `v1.106.0` | Server below the minimum: the SDK must refuse it |
| v1.107.0 – v1.110.0 | v1.10 | `v1.110.0` | Minimum version: deprecated `/_matrix/media/v3` endpoints, `server_name` on join and knock |
| v1.111.0 – v1.134.0 | v1.11 | `v1.134.0` | Authenticated media, no `via` |
| v1.135.0 – v1.162.0 | v1.12 | `v1.162.0` | `via` on join and knock |
| v1.163.0 | v1.15 | `v1.163.0` | No `use_state_after`, no application service `device_id` |
| v1.164.0 – v1.164.1 | v1.17 | `v1.164.1` | Latest release |

## Docker images

Each release is published under the same tag (with the `v` prefix) in two registries:

- `docker.io/matrixdotorg/synapse:<tag>`
- `ghcr.io/element-hq/synapse:<tag>`

All the tags listed in this document exist in both registries (checked on 2026-10-30).

## Tested releases

The `synapse-integration` Maven profile of `matrix-test` runs these releases. Last run: 2027-01-01, all passing except the tests disabled for known SDK defects.

| Release | Checked |
|---|---|
| `v1.106.0` | The SDK refuses to build a client |
| `v1.110.0`, `v1.134.0`, `v1.162.0`, `v1.163.0`, `v1.164.1` | `/versions` before and after login, media upload and download, join by alias with `via` and `server_name` |

```bash
./mvnw -Psynapse-integration -pl matrix-test -am verify
```

On `v1.164.1`, the endpoint tests also send each endpoint which the [coverage inventory](../matrix-test/src/test/resources/coverage/endpoints.txt) records as `tested`, and a short scenario runs with every HTTP transport and JSON codec pair (see [`matrix-test`](../matrix-test/README.md#endpoint-coverage)). The inventory lists what is not covered and why.

Not covered by these tests: v1.18 and v1.19 behaviour, the retry after `M_UNRECOGNIZED`, the pre-stable unstable feature flags and the warnings for newer parameters (unit tests only). Releases published after the "Last checked" date are not listed.

## Limits

- **Advertising a version does not prove full support.** Synapse may implement a feature before it advertises the version that introduced it (for example `use_state_after`, available behind the `msc4222_enabled` experimental flag before v1.164.0), and may advertise a version with parts still missing. The tests check the behaviour, not only the advertised versions.
- **v1.18 and v1.19 cannot be tested with Synapse** until a release advertises them.
- **Synapse only.** Other homeserver implementations may behave differently with unknown parameters (see [server-version-compatibility.md](architecture/server-version-compatibility.md#removing-unsupported-parameters-instead-of-refusing)).

## How this matrix was built

Source of truth: the `versions` list returned by Synapse, read in its source code at each release tag:

- up to v1.162.0: `synapse/rest/client/versions.py`;
- from v1.163.0: `rust/src/handlers/versions.rs` (the endpoint moved to Rust).

The Synapse changelog (`CHANGES.md` and `docs/changelogs/`) is not enough on its own. For example, v1.13 appears in the list of v1.163.0 without a changelog entry.

To update the matrix after a new Synapse release, read the `versions` list in `rust/src/handlers/versions.rs` at the new tag, add a row, and update the "Last checked" date.
