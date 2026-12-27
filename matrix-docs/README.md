# matrix-docs

User documentation of the SDK, published as the project site on GitHub Pages
(<https://fherbreteau.github.io/matrix-sdk-parent/>) by the `pages.yml` workflow.

- `mkdocs.yml`, `docs/`: the [MkDocs Material](https://squidfunk.github.io/mkdocs-material/) site.

The code examples are written in the pages and are not compiled by the build: check them when the API changes.

This module is not published to Maven Central.

## Building the site locally

```bash
cd matrix-docs
python -m pip install -r requirements.txt
mkdocs serve            # live preview on http://127.0.0.1:8000
mkdocs build --strict   # what the CI runs: fails on broken links
```
