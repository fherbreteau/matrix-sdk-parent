# Spec Delta

## MODIFIED Requirements

### Requirement: Project documentation identifies supported usage and build expectations
Implemented: Project documentation MUST identify supported usage and build expectations. The README describes module selection, provider setup, Java and build requirements, compatibility target, and testing strategy. The MkDocs site is maintained in `matrix-docs`; the Java examples of the site and the README MUST be compiled by the default build.

#### Scenario: Developer consults the project entry point
- **WHEN** a developer needs to identify the SDK's purpose or start using it
- **THEN** the README describes the project and links to user documentation

#### Scenario: Developer consults detailed user guidance
- **WHEN** a developer visits the published documentation site
- **THEN** the site serves documentation maintained by the documentation module

#### Scenario: An API change breaks an example
- **WHEN** a public API used by an example changes incompatibly
- **THEN** the default build fails
