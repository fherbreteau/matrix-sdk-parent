## ADDED Requirements

### Requirement: Snapshots of main are published to GitHub Packages
Each successful build of a push to `main` with a snapshot project version SHALL publish that commit's artifacts to the GitHub Packages Maven registry of the repository, with their source and Javadoc jars, without `matrix-test` or `matrix-tck`. It SHALL NOT change the Maven Central publication.

#### Scenario: Build of main succeeds
- **WHEN** the build of a push to `main` succeeds and the project version ends with `-SNAPSHOT`
- **THEN** the parent POM, the model, the core, the HTTP transports and the JSON codecs of that commit are deployed to GitHub Packages
- **AND** each published jar module comes with its source and Javadoc jars

#### Scenario: Build is not a successful build of main
- **WHEN** the build fails, is cancelled, or runs for a pull request or a release tag
- **THEN** nothing is deployed to GitHub Packages

#### Scenario: Main carries a release version
- **WHEN** the build of the release preparation commit succeeds
- **THEN** nothing is deployed to GitHub Packages
