# Tasks

## 1. Pages workflow

- [x] 1.1 Pass `matrix-docs/site` to `fetch-latest-javadoc.sh`; verify it matches the path of the uploaded artifact.
- [x] 1.2 Fall back to the latest snapshot and fail on other errors; verify each scenario with a stubbed `curl`.
- [x] 1.3 Run after *Publish Snapshot* and grant `packages: read` to the build job.
- [x] 1.4 Update the CI documentation and the API page of the site; verify `mkdocs build --strict`.
- [x] 1.5 After the merge, verify that the deployed site serves `/apidocs/latest/<module>/` for each published module.
- [x] 1.6 Fetch the newest snapshot when the metadata also lists earlier builds; verify with a stubbed `curl`.
