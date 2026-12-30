# Spec Delta

## ADDED Requirements

### Requirement: Published modules declare their public boundary
Every published artifact SHALL be a named Java module that exports only its public packages and declares its service providers, and SHALL keep working on the class path.

#### Scenario: Application on the module path
- **WHEN** it requires the core, one transport and one codec
- **THEN** the providers are discovered and requests work

#### Scenario: Application imports an internal package
- **WHEN** it compiles on the module path against an `internal` package
- **THEN** compilation fails

#### Scenario: Application on the class path
- **WHEN** it uses the same artifacts without descriptors of its own
- **THEN** behaviour is unchanged
