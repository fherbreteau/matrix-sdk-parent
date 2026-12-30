# Design

## Context

The pages hold about 25 Java blocks; `pymdownx.snippets` is already enabled in `mkdocs.yml`.

## Goals / Non-Goals

**Goals:**

- One source for each example.

**Non-Goals:**

- Running the examples against a homeserver.

## Decisions

### Snippets included from compiled sources

Alternative: extract code blocks from Markdown and compile them, rejected because fragments need hidden context.

### README checked by comparison

GitHub cannot include files.

## Risks / Trade-offs

- [GitHub shows snippet markers instead of code when browsing pages] → the published site is the documented entry point.
