# Proposal

## Why

Project documentation is marked partially implemented: the code examples of the site are not compiled, so they can silently stop matching the API.

## What Changes

- Move the Java examples of the README and the guide into compiled sources and include them in the pages.
- Fail the build when an example does not compile.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-documentation`: documentation examples are compiled by the build

## Impact

- A new unpublished Maven module under `matrix-docs`, `mkdocs.yml`, the Pages workflow.
- Not published to Maven Central or GitHub Packages.
