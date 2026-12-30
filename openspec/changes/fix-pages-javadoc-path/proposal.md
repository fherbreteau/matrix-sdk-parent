# Proposal

## Why

The Pages workflow extracts the released Javadoc into `bot-sdk-docs/site`, a path left over from another project, while it uploads `matrix-docs/site`. The deployment succeeds but the site has no Javadoc.

## What Changes

- Extract the released Javadoc into the directory of the site that is deployed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `project-documentation`: the published site serves the Javadoc of the released modules

## Impact

- `.github/workflows/pages.yml` only. No code or API change.
