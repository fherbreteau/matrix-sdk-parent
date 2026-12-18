# project-documentation Specification

## Purpose

Describes the user-facing documentation and project guidance that help Java developers adopt, build, and understand the Matrix SDK.

## Requirements

### Requirement: Project documentation identifies supported usage and build expectations
Partially implemented: Project documentation MUST identify supported usage and build expectations. The README describes module selection, provider setup, Java and build requirements, compatibility target, and testing strategy. Some statements overstate current behavior, including background `/sync` processing, HTTP coverage in the TCK, and stable public API. The MkDocs site and compile-checked examples are maintained in `matrix-docs`.

#### Scenario: Developer consults the project entry point
- **WHEN** a developer needs to identify the SDK's purpose or start using it
- **THEN** the README describes the project and links to user documentation

#### Scenario: Developer consults detailed user guidance
- **WHEN** a developer visits the published documentation site
- **THEN** the site serves documentation maintained by the documentation module

### Requirement: Architecture documentation distinguishes decisions from implementation
Project documentation MUST record accepted designs, open decisions, and known implementation gaps, and MUST NOT present planned behavior as implemented behavior.

#### Scenario: A design is accepted but not implemented
- **WHEN** project documentation describes that design
- **THEN** it identifies the implementation status and limitations

#### Scenario: A current behavior differs across project entry points
- **WHEN** the README and MkDocs site describe synchronization, compatibility enforcement, room-version checks, or test coverage
- **THEN** those descriptions distinguish implemented behavior from planned behavior and known limitations
