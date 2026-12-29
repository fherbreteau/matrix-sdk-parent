## Context

`build.yml` runs on pushes and pull requests to `main`, and is also called by `release.yml` on release tags. The parent POM declares no `distributionManagement`; Maven Central publication is configured entirely in the `release` profile.

## Decisions

- **Separate workflow triggered by `workflow_run`**, rather than a job in `build.yml`. It runs only once every job of `Build` has succeeded. A job in `build.yml` would need `packages: write`, which every caller of the reusable workflow must also grant, so `release.yml` would have to change.
- **Guards**: the run publishes only if the `Build` concluded with `success`, was triggered by a `push` (not a pull request, including one from a fork branch named `main`), on `main`, in this repository.
- **Exact commit**: check out `workflow_run.head_sha`, the commit that was built, not the current head of `main`.
- **Release versions are skipped**: the workflow reads the project version and deploys only if it ends with `-SNAPSHOT`.
- **Repository given on the command line** (`-DaltDeploymentRepository`), so no POM declares a `distributionManagement` that could interfere with releases.
- **Source and Javadoc jars** are attached by a `snapshot` profile, with the same Javadoc settings as the `release` profile. The `release` profile cannot be reused: it also signs and publishes to Maven Central.
- **Test modules** are excluded with `-pl '!matrix-test,!matrix-tck'`; no other module depends on them.
- **Credentials**: the workflow `GITHUB_TOKEN` with `packages: write`; no new secret.
- **No tests in the deployment**: the `Build` already ran them on the same commit (`-DskipTests`).

## Risks / Trade-offs

- GitHub Packages requires authentication even to download from a public repository: consumers need a token with `read:packages`.
- A `workflow_run` workflow only runs once its file is on `main`, so publication can only be verified after the merge.
- Re-running an old `Build` of `main` publishes its commit again, which becomes the latest snapshot until the next push.
- A `Build` cancelled by a newer push publishes nothing; the newer one does.
