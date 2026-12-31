# Proposal

## Why

The Pages workflow extracts the released Javadoc into `bot-sdk-docs/site`, a path left over from another project, while it uploads `matrix-docs/site`. The deployment succeeds but the site has no Javadoc.

The SDK has no release yet, so there is no released Javadoc to serve either, while each build of `main` publishes snapshot Javadoc jars to GitHub Packages.

## What Changes

- Extract the Javadoc into the directory of the site that is deployed.
- Serve the latest GitHub Packages snapshot Javadoc of a module that has no release.
- Redeploy the site after each snapshot publication.
- Fail on a download error other than a missing artifact.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-documentation`: the published site serves the Javadoc of the published modules

## Impact

- `pages.yml` (trigger, `packages: read`) and `fetch-latest-javadoc.sh`.
- `docs/ci-and-release.md` and the API page of the site.
- No Java code or API change.
