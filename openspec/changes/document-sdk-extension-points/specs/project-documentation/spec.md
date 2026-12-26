# Spec Delta

## ADDED Requirements

### Requirement: User documentation explains how to use new event and state types
The documentation MUST state, for state events, timeline events, message types, account data and to-device events, how an application registers, sends and reads a type the SDK does not define, or that the operation is not supported.

#### Scenario: Application adds a supported type
- **WHEN** a developer follows the guide for a kind of type the SDK supports
- **THEN** the guide shows its definition, registration, sending and reading, including how record component names map to JSON keys

#### Scenario: Application needs an unsupported operation
- **WHEN** a developer looks for an operation the SDK does not support for a new type
- **THEN** the documentation says so and gives a workaround only if it has been verified

### Requirement: User documentation explains how to use unreleased specification features
The documentation MUST explain how an application can implement a Matrix feature that is not part of the official specification, and which parts require calls made outside the SDK.

#### Scenario: Feature uses new types or properties
- **WHEN** a proposal adds event types or properties under unstable identifiers
- **THEN** the guide shows how to register and exchange them and how to check the features a homeserver advertises

#### Scenario: Feature adds an endpoint
- **WHEN** a proposal adds an endpoint the client does not offer
- **THEN** the guide states that the application makes the HTTP request itself and which access token it can use

## MODIFIED Requirements

### Requirement: Project documentation identifies supported usage and build expectations
Partially implemented: Project documentation MUST identify supported usage and build expectations. The README describes module selection, provider setup, Java and build requirements, compatibility target, and testing strategy. Some statements overstate current behavior, including background `/sync` processing, HTTP coverage in the TCK, and stable public API. The MkDocs site is maintained in `matrix-docs`; its code examples are not yet compiled by the build.

#### Scenario: Developer consults the project entry point
- **WHEN** a developer needs to identify the SDK's purpose or start using it
- **THEN** the README describes the project and links to user documentation

#### Scenario: Developer consults detailed user guidance
- **WHEN** a developer visits the published documentation site
- **THEN** the site serves documentation maintained by the documentation module
