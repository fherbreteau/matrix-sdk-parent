## 1. Workflow

- [x] 1.1 Add the `snapshot` profile (source and Javadoc jars) to the parent POM
- [x] 1.2 Add `.github/workflows/snapshot.yml` with the guards of the design, actions pinned to commit SHAs

## 2. Documentation

- [x] 2.1 Describe the workflow in `docs/ci-and-release.md`
- [x] 2.2 Explain how to consume the snapshots in `README.md` and `matrix-docs/docs/installation.md`
- [x] 2.3 Add a `CHANGELOG.md` entry

## 3. Verification

- [x] 3.1 Deploy to a local directory with the workflow's Maven arguments and check the published modules
- [x] 3.2 Lint the workflow and build the documentation site
- [ ] 3.3 After the merge, check that the first run publishes the snapshot
