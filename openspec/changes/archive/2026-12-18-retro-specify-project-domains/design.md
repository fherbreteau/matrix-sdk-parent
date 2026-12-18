# Design

## Context

See [proposal.md](proposal.md) for motivation. The repository already has a multi-module Maven build, extensive architecture documentation, a README, and source/test evidence; OpenSpec currently has no capability specs. The baseline must describe current observable behavior without conflating it with accepted designs or future work.

## Goals / Non-Goals

**Goals:**
- Establish one durable capability per major project domain.
- Keep requirements behavior-oriented and scenarios verifiable.
- Label each requirement's implementation state wherever the code does not yet fulfill the intended behavior.
- Use existing architecture documents as the source for accepted but incomplete decisions.

**Non-Goals:**
- Change runtime behavior, APIs, dependencies, tests, or user documentation.
- Treat the retrospective baseline as proof that every Matrix endpoint or edge case is implemented.
- Replace detailed architecture documents or the Matrix specification.

## Decisions

- **Organize by durable capability domains.** Use separate specs for SDK API/models, HTTP transports, JSON codecs, server compatibility/synchronization, testing/conformance, and project documentation. This follows the module and architecture boundaries and avoids one unmaintainable catch-all spec.
- **Make status part of requirement text.** Mark requirements as implemented, partially implemented, planned, accepted but not implemented, or open as evidence indicates. This avoids accidentally turning roadmap decisions into current promises.
- **Prefer observable contracts to implementation names.** Describe provider selection, payload conversion, lifecycle behavior, or sync outcomes; keep library/class detail in supporting project documentation rather than normative requirements.
- **Use scenarios to expose current limitations.** Where a desired feature is absent, describe that absence as a status-labeled requirement and provide a scenario so future implementation can deliberately change the contract.
- **Keep this capture in a change rather than writing directly to main specs.** Review and validate the full baseline before archiving it into the durable `openspec/specs/` tree.

## Risks / Trade-offs

- [Risk] Documentation may overstate behavior or misclassify implementation status -> Mitigation: cross-check against source, tests, README, and architecture documents; retain explicit status labels and conservative wording.
- [Risk] A broad domain can hide endpoint-specific gaps -> Mitigation: keep scenarios scoped to tested behavior and defer detailed endpoint contracts to follow-up capability refinement.
- [Trade-off] Status labels in requirement text are less machine-structured than separate metadata -> Mitigation: this is a concise initial baseline; split capability requirements further as implementation and testing mature.

## Migration Plan

No runtime migration is needed. After reviewing and validating the six capability specs, archive the OpenSpec change to add the capability files to the durable spec tree. Correct any discovered mismatch before archival.
