# Spec Delta

## ADDED Requirements

### Requirement: The published site serves the latest Javadoc
The deployed site MUST serve, under `/apidocs/latest/<module>/`, the Javadoc of the latest Maven Central release of each published module, or, for a module without a release, of its latest snapshot in GitHub Packages. A module with neither MUST be skipped without failing the deployment. A download error other than a missing artifact MUST fail the deployment. The site MUST be redeployed after each successful release and snapshot publication.

#### Scenario: A module has a release
- **WHEN** the site is deployed
- **THEN** the Javadoc of its latest release is served, even if a newer snapshot exists

#### Scenario: A module only has a snapshot
- **WHEN** the site is deployed and the module has no release
- **THEN** the Javadoc of its latest snapshot is served

#### Scenario: A module has no publication
- **WHEN** the site is deployed and the module has neither a release nor a snapshot
- **THEN** the module is skipped and the deployment succeeds

#### Scenario: A repository cannot be read
- **WHEN** Maven Central or GitHub Packages answers with an error other than a missing artifact
- **THEN** the site is not deployed
