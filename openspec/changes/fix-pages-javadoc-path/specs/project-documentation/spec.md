# Spec Delta

## ADDED Requirements

### Requirement: The published site serves the released Javadoc
The deployed site MUST serve the Javadoc of the latest Maven Central release of each published module under `/apidocs/latest/<module>/`. A module without a release MUST be skipped without failing the deployment.

#### Scenario: A module has a release
- **WHEN** the site is deployed
- **THEN** its latest Javadoc is served under `/apidocs/latest/<module>/`

#### Scenario: A module has no release
- **WHEN** the site is deployed
- **THEN** the module is skipped and the deployment succeeds
