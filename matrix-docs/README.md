# matrix-docs

User documentation of the SDK, published as the project site on GitHub Pages
(<https://fherbreteau.github.io/matrix-sdk-parent/>) by the `pages.yml` workflow.

- `mkdocs.yml`, `docs/`: the [MkDocs Material](https://squidfunk.github.io/mkdocs-material/) site.
- `src/main/java`: the code examples of the guides, compiled by the Maven build against the current API, so that an
  example that no longer compiles breaks the build. A page includes an example with the snippets syntax:
  `--8<-- "src/main/java/<path>/Example.java"` (paths relative to this directory).

This module is not published to Maven Central.

## Building the site locally

```bash
cd matrix-docs
python -m pip install -r requirements.txt
mkdocs serve            # live preview on http://127.0.0.1:8000
mkdocs build --strict   # what the CI runs: fails on broken links
```
