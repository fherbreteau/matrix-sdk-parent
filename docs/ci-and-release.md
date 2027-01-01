# Continuous integration and release

How the GitHub Actions workflows build, check, document and release the project, and what a maintainer must set up once on GitHub, SonarCloud and Maven Central.

## Workflows

| Workflow | File | Triggers | What it does |
|---|---|---|---|
| Build | [`build.yml`](../.github/workflows/build.yml) | push and pull request on `main`; called by *Release* | `./mvnw verify` on JDK 21 and 25 (formatting check, compilation, tests, JaCoCo coverage); Javadoc check on JDK 21; [Synapse integration tests](#synapse-integration-tests) on JDK 21 (job `integration`); SonarCloud analysis (job `quality`) |
| Security Scanning | [`security.yml`](../.github/workflows/security.yml) | push and pull request on `main`; every Monday | CodeQL analysis of the Java code; Trivy scan of the dependencies (`CRITICAL` and `HIGH`). Results in the **Security** tab (public repository only, see [below](#repository-visibility)); they do not fail the build |
| Publish Snapshot | [`snapshot.yml`](../.github/workflows/snapshot.yml) | after a successful *Build* of a push to `main` | Deploys the snapshot of the built commit, with source and Javadoc jars (`-Psnapshot`), to [GitHub Packages](#snapshots) |
| GitHub Pages | [`pages.yml`](../.github/workflows/pages.yml) | pull request and push on `main` touching the site; after a successful *Release* or *Publish Snapshot*; manual | Builds the MkDocs site of [`matrix-docs`](../matrix-docs/README.md) (`mkdocs build --strict`), adds the Javadoc of each published module under `/apidocs/latest/<module>/` (latest Maven Central release, else latest [snapshot](#snapshots)), deploys to <https://fherbreteau.github.io/matrix-sdk-parent/>. A pull request only builds the site |
| Prepare Release | [`prepare-release.yml`](../.github/workflows/prepare-release.yml) | manual, with the version | Updates `CHANGELOG.md`, the Maven snippet of the site and the project version, commits on `main`, pushes the `vX.Y.Z` tag, then moves `main` to the next development version |
| Release | [`release.yml`](../.github/workflows/release.yml) | push of a `v*.*.*` tag; manual, with the tag | Runs *Build* on the tag, publishes to Maven Central (`-Prelease`), creates the GitHub release with the jars and generated notes |

### Repository visibility

The repository is public. The features that need a public repository (or a paid plan) are disabled automatically in a private one, such as a private fork:

| Workflow | Private repository | Public repository |
|---|---|---|
| Build | `quality` job skipped: no SonarCloud analysis | SonarCloud analysis when `SONAR_TOKEN` is defined |
| Security Scanning | CodeQL skipped; Trivy prints its report in the job logs | CodeQL and Trivy results uploaded to the **Security** tab |
| GitHub Pages | no deployment | site deployed |

Build and GitHub Pages read the `private` flag from the event payload. Security Scanning reads it from the repository API, because the payload of its scheduled runs does not describe the repository.

[Dependabot](../.github/dependabot.yml) opens weekly pull requests for the Maven dependencies and plugins and for the GitHub Actions. Every action is pinned to a full commit SHA, with its version in a comment; Dependabot updates both.

### Branch and OpenSpec workflow

The `main` branch is protected by the **Main branch PR and CI policy** ruleset. Changes must be made on a dedicated branch and merged through a pull request; the required *Build and test - JDK 21* and *Build and test - JDK 25* checks must pass. The existing **Release App** ruleset allows the repository admin role to bypass the pull-request requirement for the automated *Prepare Release* workflow; this role bypass is not technically limited to that workflow, so maintainers should use it only for release preparation.

For code or behavior changes, create and validate a complete OpenSpec plan before implementation. Keep the implementation on a dedicated branch based on current `main`, link the plan from the pull request, and implement only its tasks. Urgent fixes still require a minimal plan before code changes. Purely editorial documentation changes may omit OpenSpec but still require a branch and pull request. See [AGENTS.md](../AGENTS.md) for the repository workflow guidance.

### Checks on each pull request

- **Formatting**: `spotless:check` runs during `validate`, see [README](../README.md#code-style).
- **Javadoc**: every module fails on any Javadoc warning (`failOnWarnings` in the [parent POM](../pom.xml)).
- **Site**: a pull request touching `matrix-docs` or the Pages workflow and script builds the site with `mkdocs build --strict`.
- **Integration tests**: see [below](#synapse-integration-tests).
- **SonarCloud**: the `quality` job only runs when the repository is **public** and the `SONAR_TOKEN` secret is defined. The job is also skipped in forks, and its analysis for pull requests opened from a fork, which receive no secret.

### Synapse integration tests

The `integration` job of *Build* runs after `build`, on JDK 21, with the Docker daemon of the GitHub-hosted runner:

```bash
./mvnw -B -ntp -Psynapse-integration -pl matrix-test -am verify
```

It runs every test of [`matrix-test`](../matrix-test/README.md), including the version compatibility tests and their Synapse images. Because *Release* calls *Build*, a failing integration test also blocks publication. The job is separate so that it can be run again alone, for example after a failed image pull. It is not a required check of the **Main branch PR and CI policy** ruleset: a pull request can be merged while it fails until a maintainer adds it to the ruleset.

## Release procedure

1. Check that the `[Unreleased]` section of [`CHANGELOG.md`](../CHANGELOG.md) lists the changes to release: *Prepare Release* fails when it is empty. Keep each entry on a single line.
2. Run **Actions › Prepare Release › Run workflow** with the version:
   - `X.Y.Z-rcN` for a release candidate: its changelog section is created from `[Unreleased]`, and `main` goes back to `X.Y.Z-SNAPSHOT`;
   - `X.Y.Z` for a final release: the changelog merges `[Unreleased]` and the `X.Y.Z-rcN` sections, the site snippet points at `X.Y.Z`, and `main` moves to `X.(Y+1).0-SNAPSHOT`.
3. The tag push starts **Release**, which builds the tag, publishes it to Maven Central and creates the GitHub release (marked as pre-release for a release candidate).
4. **GitHub Pages** redeploys the site with the Javadoc of the new release.

Published artifacts: `matrix-sdk-parent` (POM), `matrix-model`, `matrix-core`, the HTTP transports (`matrix-http-*`) and the JSON codecs (`matrix-json-*`). The internal test modules `matrix-test` and `matrix-tck` are listed in `excludeArtifacts` of the `release` profile of the [parent POM](../pom.xml) and are not published. The GitHub release attaches the jars (main, sources and Javadoc) of `matrix-model`, `matrix-core`, the HTTP transports and the JSON codecs.

## Snapshots

*Publish Snapshot* deploys to the GitHub Packages Maven registry of the repository (`https://maven.pkg.github.com/fherbreteau/matrix-sdk-parent`), with the workflow `GITHUB_TOKEN`: no secret or setup is needed. It publishes the same modules as a release, and nothing when the version of the built commit is not a `-SNAPSHOT` (the release commit of *Prepare Release*). The repository is given on the command line, so it has no effect on the publication to Maven Central.

Re-running an old *Build* of `main` publishes its commit again, which stays the latest snapshot until the next push. See [Use the published snapshots](../matrix-docs/docs/installation.md#use-the-published-snapshots) to consume them.

## One-time setup

### Secrets and variables

Repository settings › Secrets and variables › Actions:

| Name | Kind | Used by | Content |
|---|---|---|---|
| `SONAR_TOKEN` | secret | Build, Release | SonarCloud token (My Account › Security) |
| `OSSRH_USERNAME` | secret | Release | Username of the Maven Central Portal user token |
| `OSSRH_TOKEN` | secret | Release | Password of the Maven Central Portal user token |
| `OSSRH_GPG_SECRET_KEY` | secret | Release | ASCII-armored private GPG key that signs the artifacts |
| `OSSRH_GPG_SECRET_KEY_PASSWORD` | secret | Release | Passphrase of that key |
| `RELEASE_TOKEN` | secret | Prepare Release | Fine-grained personal access token of a repository admin, with *Contents: read and write* on this repository |
| `RELEASE_ADMINS` | variable | Prepare Release | Space-separated GitHub logins allowed to prepare a release; defaults to `fherbreteau` |

`RELEASE_TOKEN` is needed for two reasons: the release preparation pushes directly to `main`, which the branch rules only allow to the admin role; and a tag pushed with the default `GITHUB_TOKEN` would not trigger the *Release* workflow.

### GitHub

- **Environments**: create `release` (used by *Prepare Release* and the publication job of *Release*); restrict it to the `main` branch and `v*` tags, and add required reviewers if wanted.
- **Branch rules** on `main`: require the *Build* checks; allow the repository admin role to bypass the pull request requirement, for the commits of *Prepare Release*.
- **Pages**: Settings › Pages › Source: **GitHub Actions**.
- **Code security**: enable Dependabot alerts and code scanning (CodeQL and Trivy results are uploaded as SARIF).

### SonarCloud

SonarCloud only analyzes a public repository, see [Checks on each pull request](#checks-on-each-pull-request).


- Import the GitHub repository in the `fherbreteau` organization: project key `fherbreteau_matrix-sdk-parent` (set in the parent POM).
- **Disable Automatic Analysis** (Administration › Analysis Method): the analysis runs from the CI, and SonarCloud refuses a CI analysis while automatic analysis is enabled.
- Quality gate: the default *Sonar way* gate requires 80 % coverage on new code.

### Maven Central

- The `io.github.fherbreteau` namespace is already verified on the Central Portal (used by `vodozemac-java`).
- Generate a user token on the Central Portal for `OSSRH_USERNAME` and `OSSRH_TOKEN`.
- Publish the public part of the GPG key on a key server (for example `keys.openpgp.org`), so that Central can check the signatures.
